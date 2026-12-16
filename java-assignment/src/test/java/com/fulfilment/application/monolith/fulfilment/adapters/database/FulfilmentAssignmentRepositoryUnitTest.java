package com.fulfilment.application.monolith.fulfilment.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.products.Product;
import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

/** Tests repository mapping and delegation independently of JPA and entity mapping logic. */
class FulfilmentAssignmentRepositoryUnitTest {

  /** Resolves each domain reference, persists the entity, and returns its generated identifier. */
  @Test
  void createsAssignmentFromDomainIds() {
    var repository = spy(new FulfilmentAssignmentRepository());
    var entityManager = mock(EntityManager.class);
    doReturn(entityManager).when(repository).getEntityManager();
    var store = new Store();
    var product = new Product();
    var warehouse = new DbWarehouse();
    when(entityManager.getReference(Store.class, 12L)).thenReturn(store);
    when(entityManager.getReference(Product.class, 23L)).thenReturn(product);
    when(entityManager.getReference(DbWarehouse.class, 34L)).thenReturn(warehouse);
    doAnswer(invocation -> {
      invocation.getArgument(0, DbFulfilmentAssignment.class).id = 41L;
      return null;
    }).when(repository).persist(any(DbFulfilmentAssignment.class));
    var assignment = new FulfilmentAssignment();
    assignment.storeId = 12L;
    assignment.productId = 23L;
    assignment.warehouseId = 34L;

    repository.create(assignment);

    var entity = ArgumentCaptor.forClass(DbFulfilmentAssignment.class);
    verify(repository).persist(entity.capture());
    assertSame(store, entity.getValue().store);
    assertSame(product, entity.getValue().product);
    assertSame(warehouse, entity.getValue().warehouse);
    assertEquals(41L, assignment.id);
  }

  /** Delegates mapping of an existing row and returns null for an absent assignment. */
  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void readsAssignmentAsDomainModel(boolean found) {
    var repository = spy(new FulfilmentAssignmentRepository());
    var entity = mock(DbFulfilmentAssignment.class);
    var assignment = new FulfilmentAssignment();
    doReturn(found ? entity : null).when(repository).findById(41L);
    if (found) {
      when(entity.toFulfilmentAssignment()).thenReturn(assignment);
    }

    assertSame(found ? assignment : null, repository.findAssignmentById(41L));

    verify(repository).findById(41L);
    if (found) {
      verify(entity).toFulfilmentAssignment();
    } else {
      verifyNoInteractions(entity);
    }
  }
}
