package com.fulfilment.application.monolith.fulfilment.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.fulfilment.application.monolith.fulfilment.adapters.database.DbFulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.adapters.database.FulfilmentAssignmentRepository;
import com.fulfilment.application.monolith.products.Product;
import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import com.fulfilment.api.beans.AssignFulfilmentRequest;
import com.fulfilment.api.beans.FulfilmentAssignmentResponse;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Verifies each BONUS limit through HTTP with independently created PostgreSQL data. */
@QuarkusTest
class FulfilmentLimitsHttpTest {

  @Inject EntityManager entityManager;
  @Inject FulfilmentAssignmentRepository repository;

  private final List<Store> stores = new ArrayList<>();
  private final List<Product> products = new ArrayList<>();
  private final List<DbWarehouse> warehouses = new ArrayList<>();

  /** Removes only this test's assignments and referenced objects after committed HTTP calls. */
  @AfterEach
  void cleanUp() {
    QuarkusTransaction.requiringNew().run(() -> {
      if (!stores.isEmpty()) {
        repository.delete("store.id in ?1", stores.stream().map(store -> store.id).toList());
      }
      stores.forEach(store -> entityManager.remove(entityManager.getReference(Store.class, store.id)));
      products.forEach(product ->
          entityManager.remove(entityManager.getReference(Product.class, product.id)));
      warehouses.forEach(warehouse ->
          entityManager.remove(entityManager.getReference(DbWarehouse.class, warehouse.id)));
    });
  }

  /** Accepts each exact boundary, then rejects exceeding only that limit without adding a row. */
  @ParameterizedTest
  @EnumSource(Limit.class)
  void acceptsBoundaryAndRejectsExcess(Limit limit) {
    var requests = QuarkusTransaction.requiringNew().call(() -> limitRequests(limit));

    assertSaved(post(requests.boundary()), requests.boundary());
    assertEquals(limit.maximum, distinctCount(limit, requests.boundary()));
    long beforeRejection = QuarkusTransaction.requiringNew().call(() -> repository.count());

    given()
        .contentType("application/json")
        .body(requests.excess())
        .post("/fulfilment")
        .then()
        .statusCode(400)
        .body("error", containsString(limit.message));

    QuarkusTransaction.requiringNew().run(() -> {
      assertEquals(beforeRejection, repository.count());
      assertEquals(0, repository.count(
              "store.id = ?1 and product.id = ?2 and warehouse.id = ?3",
              requests.excess().getStoreId(),
              requests.excess().getProductId(),
              requests.excess().getWarehouseId()
      ));
    });
    assertEquals(limit.maximum, distinctCount(limit, requests.boundary()));
  }

  /** Allows a new assignment at a full limit when its warehouse or product is already counted. */
  @ParameterizedTest
  @EnumSource(value = Limit.class, names = {"WAREHOUSES_PER_STORE", "PRODUCTS_PER_WAREHOUSE"})
  void reusesExistingMembershipAtFullLimit(Limit limit) {
    var request = QuarkusTransaction.requiringNew().call(() -> existingMembershipRequest(limit));
    assertEquals(limit.maximum, distinctCount(limit, request));
    long before = QuarkusTransaction.requiringNew().call(() -> repository.count());

    assertSaved(post(request), request);

    assertEquals(limit.maximum, distinctCount(limit, request));
    assertEquals(before + 1, QuarkusTransaction.requiringNew().call(() -> repository.count()));
  }

  /** Creates a boundary request and an excess request while leaving the other two limits valid. */
  private Requests limitRequests(Limit limit) {
    var store = store();
    var product = product();
    switch (limit) {
      case WAREHOUSES_PER_PRODUCT -> persistAssignment(
              store,
              product,
              warehouse()
      );
      case WAREHOUSES_PER_STORE -> {
        for (int i = 0; i < 2; i++) {
          persistAssignment(
                  store,
                  product,
                  warehouse()
          );
        }
        product = product();
      }
      case PRODUCTS_PER_WAREHOUSE -> {
        var warehouse = warehouse();
        for (int i = 0; i < 4; i++) {
          persistAssignment(
                  store,
                  product(),
                  warehouse
          );
        }
        var boundary = request(
                store,
                product,
                warehouse
        );
        var excess = request(
                store,
                product(),
                warehouse
        );
        return new Requests(boundary, excess);
      }
    }
    var boundary = request(
            store,
            product,
            warehouse()
    );
    var excess = request(
            store,
            product,
            warehouse()
    );
    return new Requests(boundary, excess);
  }

  /** Fills a limit, then prepares a new assignment that does not increase its distinct count. */
  private AssignFulfilmentRequest existingMembershipRequest(Limit limit) {
    var store = store();
    var product = product();
    var warehouse = warehouse();
    persistAssignment(
            store,
            product,
            warehouse
    );
    if (limit == Limit.WAREHOUSES_PER_STORE) {
      for (int i = 0; i < 2; i++) {
        persistAssignment(
                store,
                product(),
                warehouse()
        );
      }
      product = product();
    } else {
      for (int i = 0; i < 4; i++) {
        persistAssignment(
                store,
                product(),
                warehouse
        );
      }
      store = store();
    }
    return request(
            store,
            product,
            warehouse
    );
  }

  /** Reads the distinct count relevant to the tested limit in a separate transaction. */
  private long distinctCount(Limit limit, AssignFulfilmentRequest request) {
    return QuarkusTransaction.requiringNew().call(() -> switch (limit) {
      case WAREHOUSES_PER_PRODUCT ->
          repository.countWarehousesByStoreAndProduct(request.getStoreId(), request.getProductId());
      case WAREHOUSES_PER_STORE -> repository.countWarehousesByStore(request.getStoreId());
      case PRODUCTS_PER_WAREHOUSE -> repository.countProductsByWarehouse(request.getWarehouseId());
    });
  }

  /** Sends a generated request DTO and expects the assignment creation status. */
  private FulfilmentAssignmentResponse post(AssignFulfilmentRequest request) {
    return given()
        .contentType("application/json")
        .body(request)
        .post("/fulfilment")
        .then()
        .statusCode(201)
        .extract()
        .as(FulfilmentAssignmentResponse.class);
  }

  /** Checks the HTTP response and the assignment committed by the application. */
  private void assertSaved(FulfilmentAssignmentResponse response, AssignFulfilmentRequest request) {
    assertNotNull(response.getId());
    assertEquals(request.getStoreId(), response.getStoreId());
    assertEquals(request.getProductId(), response.getProductId());
    assertEquals(request.getWarehouseId(), response.getWarehouseId());
    QuarkusTransaction.requiringNew().run(() -> {
      var stored = repository.findById(response.getId());
      assertNotNull(stored);
      assertEquals(request.getStoreId(), stored.store.id);
      assertEquals(request.getProductId(), stored.product.id);
      assertEquals(request.getWarehouseId(), stored.warehouse.id);
    });
  }

  /** Saves a fixture directly without invoking the validator or assignment operation under test. */
  private void persistAssignment(
          Store store,
          Product product,
          DbWarehouse warehouse
  ) {
    var assignment = new DbFulfilmentAssignment();
    assignment.store = store;
    assignment.product = product;
    assignment.warehouse = warehouse;
    entityManager.persist(assignment);
  }

  /** Builds a request DTO from independently persisted reference objects. */
  private AssignFulfilmentRequest request(
          Store store,
          Product product,
          DbWarehouse warehouse
  ) {
    var request = new AssignFulfilmentRequest();
    request.setStoreId(store.id);
    request.setProductId(product.id);
    request.setWarehouseId(warehouse.id);
    return request;
  }

  /** Persists a store with a unique name and records it for cleanup. */
  private Store store() {
    var store = new Store("S-" + UUID.randomUUID());
    entityManager.persist(store);
    stores.add(store);
    return store;
  }

  /** Persists a product with a unique name and records it for cleanup. */
  private Product product() {
    var product = new Product("P-" + UUID.randomUUID());
    entityManager.persist(product);
    products.add(product);
    return product;
  }

  /** Persists a warehouse reference without relying on the original seed records. */
  private DbWarehouse warehouse() {
    var warehouse = new DbWarehouse();
    warehouse.businessUnitCode = "LIMIT-" + UUID.randomUUID();
    warehouse.location = "AMSTERDAM-001";
    warehouse.capacity = 10;
    warehouse.stock = 0;
    warehouse.createdAt = LocalDateTime.now();
    entityManager.persist(warehouse);
    warehouses.add(warehouse);
    return warehouse;
  }

  /** Names a limit together with its allowed maximum and expected rejection message. */
  private enum Limit {
    WAREHOUSES_PER_PRODUCT(2, "at most 2 warehouses per store"),
    WAREHOUSES_PER_STORE(3, "at most 3 warehouses"),
    PRODUCTS_PER_WAREHOUSE(5, "at most 5 product types");

    private final long maximum;
    private final String message;

    /** Supplies the independent expected maximum and message for each rule. */
    Limit(long maximum, String message) {
      this.maximum = maximum;
      this.message = message;
    }
  }

  /**
   * Contains the two requests used to test a limit without depending on test execution order.
   *
   * @param boundary request reaching the allowed maximum
   * @param excess request exceeding that maximum after the boundary request
   */
  private record Requests(AssignFulfilmentRequest boundary, AssignFulfilmentRequest excess) {}
}
