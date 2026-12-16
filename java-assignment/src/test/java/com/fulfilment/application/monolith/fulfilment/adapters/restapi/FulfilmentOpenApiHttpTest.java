package com.fulfilment.application.monolith.fulfilment.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Checks the generated API route, JSON models, and creation response against the application. */
@QuarkusTest
class FulfilmentOpenApiHttpTest {

  @Inject EntityManager entityManager;
  @Inject FulfilmentAssignmentRepository repository;

  /** Posts generated request data and verifies the generated response and committed assignment. */
  @Test
  void createsAssignmentUsingGeneratedContract() {
    String suffix = UUID.randomUUID().toString();
    var store = new Store("S-" + suffix);
    var product = new Product("P-" + suffix);
    var warehouse = new DbWarehouse();
    warehouse.businessUnitCode = "OPENAPI-" + suffix;
    warehouse.location = "AMSTERDAM-001";
    warehouse.capacity = 10;
    warehouse.stock = 0;
    warehouse.createdAt = LocalDateTime.now();
    QuarkusTransaction.requiringNew().run(() -> {
      entityManager.persist(store);
      entityManager.persist(product);
      entityManager.persist(warehouse);
    });

    try {
      var request = new AssignFulfilmentRequest();
      request.setStoreId(store.id);
      request.setProductId(product.id);
      request.setWarehouseId(warehouse.id);

      var response = given()
          .contentType("application/json")
          .body(request)
          .post("/fulfilment")
          .then()
          .statusCode(201)
          .extract()
          .as(FulfilmentAssignmentResponse.class);

      assertNotNull(response.getId());
      assertEquals(store.id, response.getStoreId());
      assertEquals(product.id, response.getProductId());
      assertEquals(warehouse.id, response.getWarehouseId());
      QuarkusTransaction.requiringNew().run(() -> {
        var stored = repository.findAssignmentById(response.getId());
        assertNotNull(stored);
        assertEquals(store.id, stored.storeId);
        assertEquals(product.id, stored.productId);
        assertEquals(warehouse.id, stored.warehouseId);
      });
    } finally {
      QuarkusTransaction.requiringNew().run(() -> {
        repository.delete("store.id", store.id);
        entityManager.remove(entityManager.find(Store.class, store.id));
        entityManager.remove(entityManager.find(Product.class, product.id));
        entityManager.remove(entityManager.find(DbWarehouse.class, warehouse.id));
      });
    }
  }
}
