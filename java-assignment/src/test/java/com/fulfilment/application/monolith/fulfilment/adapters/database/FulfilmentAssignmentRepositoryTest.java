package com.fulfilment.application.monolith.fulfilment.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.FulfilmentAssignmentStore;
import com.fulfilment.application.monolith.products.Product;
import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Checks assignment storage against PostgreSQL using isolated, rolled-back test data. */
@QuarkusTest
class FulfilmentAssignmentRepositoryTest {

  @Inject FulfilmentAssignmentRepository repository;
  @Inject FulfilmentAssignmentStore assignmentStore;
  @Inject EntityManager entityManager;

  /** Saves and reads through the domain port and verifies the underlying database references. */
  @Test
  @TestTransaction
  void savesAndReadsAssignmentWithItsReferences() {
    var assignment = newAssignment();
    Long storeId = assignment.store.id;
    Long productId = assignment.product.id;
    Long warehouseId = assignment.warehouse.id;
    String storeName = assignment.store.name;
    String productName = assignment.product.name;
    String warehouseCode = assignment.warehouse.businessUnitCode;

    var model = new FulfilmentAssignment();
    model.storeId = storeId;
    model.productId = productId;
    model.warehouseId = warehouseId;
    assignmentStore.create(model);
    repository.flush();
    assertNotNull(model.id);
    Long assignmentId = model.id;
    entityManager.clear();

    var stored = assignmentStore.findAssignmentById(assignmentId);

    assertNotNull(stored);
    assertEquals(assignmentId, stored.id);
    assertEquals(storeId, stored.storeId);
    assertEquals(productId, stored.productId);
    assertEquals(warehouseId, stored.warehouseId);
    var entity = repository.findById(assignmentId);
    assertEquals(storeName, entity.store.name);
    assertEquals(productName, entity.product.name);
    assertEquals(warehouseCode, entity.warehouse.businessUnitCode);
    assertNull(assignmentStore.findAssignmentById(Long.MAX_VALUE));
  }

  /** Verifies each foreign key independently while the other two references remain valid. */
  @ParameterizedTest
  @EnumSource(Reference.class)
  @TestTransaction
  void rejectsReferenceToMissingEntity(Reference reference) {
    var assignment = newAssignment();
    switch (reference) {
      case STORE -> assignment.store = entityManager.getReference(Store.class, Long.MAX_VALUE);
      case PRODUCT -> assignment.product = entityManager.getReference(Product.class, Long.MAX_VALUE);
      case WAREHOUSE ->
          assignment.warehouse = entityManager.getReference(DbWarehouse.class, Long.MAX_VALUE);
    }

    assertThrows(PersistenceException.class, () -> {
      repository.persist(assignment);
      repository.flush();
    });
  }

  /** Counts warehouses for the exact store/product pair without mixing other assignments. */
  @Test
  @TestTransaction
  void countsDistinctWarehousesForStoreAndProduct() {
    var first = newAssignment();
    var second = newAssignment();
    repository.persist(first);
    persistAssignment(
            first.store,
            first.product,
            second.warehouse
    );
    persistAssignment(
            first.store,
            second.product,
            first.warehouse
    );
    persistAssignment(
            second.store,
            first.product,
            first.warehouse
    );
    repository.flush();
    entityManager.clear();

    assertEquals(2, assignmentStore.countWarehousesByStoreAndProduct(first.store.id, first.product.id));
    assertEquals(1, assignmentStore.countWarehousesByStoreAndProduct(first.store.id, second.product.id));
    assertEquals(1, assignmentStore.countWarehousesByStoreAndProduct(second.store.id, first.product.id));
    assertEquals(0, assignmentStore.countWarehousesByStoreAndProduct(second.store.id, second.product.id));
  }

  /** Counts a store's warehouse once even when it supplies several different products. */
  @Test
  @TestTransaction
  void countsDistinctWarehousesAcrossStoreProducts() {
    var first = newAssignment();
    var second = newAssignment();
    repository.persist(first);
    persistAssignment(
            first.store,
            second.product,
            first.warehouse
    );
    persistAssignment(
            first.store,
            first.product,
            second.warehouse
    );
    repository.persist(second);
    repository.flush();
    entityManager.clear();

    assertEquals(2, assignmentStore.countWarehousesByStore(first.store.id));
    assertEquals(1, assignmentStore.countWarehousesByStore(second.store.id));
    assertEquals(0, assignmentStore.countWarehousesByStore(Long.MAX_VALUE));
  }

  /** Counts a warehouse's product once even when it supplies that product to several stores. */
  @Test
  @TestTransaction
  void countsDistinctProductsAcrossWarehouseStores() {
    var first = newAssignment();
    var second = newAssignment();
    repository.persist(first);
    persistAssignment(
            second.store,
            first.product,
            first.warehouse
    );
    persistAssignment(
            first.store,
            second.product,
            first.warehouse
    );
    repository.persist(second);
    repository.flush();
    entityManager.clear();

    assertEquals(2, assignmentStore.countProductsByWarehouse(first.warehouse.id));
    assertEquals(1, assignmentStore.countProductsByWarehouse(second.warehouse.id));
    assertEquals(0, assignmentStore.countProductsByWarehouse(Long.MAX_VALUE));
  }

  /** Checks existing memberships used to avoid counting the same warehouse or product twice. */
  @Test
  @TestTransaction
  void findsExistingMembershipsWithinTheirScope() {
    var first = newAssignment();
    var second = newAssignment();
    repository.persist(first);
    repository.persist(second);
    repository.flush();
    entityManager.clear();

    assertTrue(assignmentStore.existsByStoreAndProductAndWarehouse(
            first.store.id,
            first.product.id,
            first.warehouse.id
    ));
    assertFalse(assignmentStore.existsByStoreAndProductAndWarehouse(
            first.store.id,
            second.product.id,
            first.warehouse.id
    ));
    assertFalse(assignmentStore.existsByStoreAndProductAndWarehouse(
            second.store.id,
            first.product.id,
            first.warehouse.id
    ));
    assertFalse(assignmentStore.existsByStoreAndProductAndWarehouse(
            first.store.id,
            first.product.id,
            second.warehouse.id
    ));
    assertTrue(assignmentStore.existsByStoreAndWarehouse(first.store.id, first.warehouse.id));
    assertFalse(assignmentStore.existsByStoreAndWarehouse(first.store.id, second.warehouse.id));
    assertTrue(assignmentStore.existsByProductAndWarehouse(first.product.id, first.warehouse.id));
    assertFalse(assignmentStore.existsByProductAndWarehouse(first.product.id, second.warehouse.id));
  }

  /** Saves a test assignment between already persisted objects. */
  private void persistAssignment(
          Store store,
          Product product,
          DbWarehouse warehouse
  ) {
    var assignment = new DbFulfilmentAssignment();
    assignment.store = store;
    assignment.product = product;
    assignment.warehouse = warehouse;
    repository.persist(assignment);
  }

  /** Persists the referenced objects without using seed data or other application operations. */
  private DbFulfilmentAssignment newAssignment() {
    String suffix = UUID.randomUUID().toString();
    var store = new Store("S-" + suffix);
    var product = new Product("P-" + suffix);
    var warehouse = new DbWarehouse();
    warehouse.businessUnitCode = "BONUS-" + suffix;
    warehouse.location = "AMSTERDAM-001";
    warehouse.capacity = 10;
    warehouse.stock = 5;
    warehouse.createdAt = LocalDateTime.now();
    entityManager.persist(store);
    entityManager.persist(product);
    entityManager.persist(warehouse);

    var assignment = new DbFulfilmentAssignment();
    assignment.store = store;
    assignment.product = product;
    assignment.warehouse = warehouse;
    return assignment;
  }

  private enum Reference {
    STORE,
    PRODUCT,
    WAREHOUSE
  }
}
