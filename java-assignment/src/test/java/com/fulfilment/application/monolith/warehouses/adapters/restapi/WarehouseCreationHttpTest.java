package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import com.warehouse.api.beans.Warehouse;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** HTTP and database integration checks for transactional warehouse creation. */
@QuarkusTest
public class WarehouseCreationHttpTest {

  @Inject WarehouseRepository repository;

  @AfterEach
  public void removeTestWarehouses() {
    QuarkusTransaction.requiringNew()
        .run(() -> repository.delete("businessUnitCode like ?1", "HTTP.CREATE.%"));
  }

  @ParameterizedTest
  @CsvSource({"1, 0", "70, 70"})
  public void createsWarehouseAtValidBoundariesAndCommitsBeforeResponse(int capacity, int stock) {
    var request = request();
    request.setCapacity(capacity);
    request.setStock(stock);
    request.setId("client-id-is-ignored");
    persistFixture(
            request.getBusinessUnitCode(),
            10,
            true
    );
    var before = LocalDateTime.now().minusSeconds(1);

    var response =
        given()
            .contentType("application/json")
            .body(request)
            .when()
            .post("/warehouse")
            .then()
            .statusCode(201)
            .extract()
            .as(Warehouse.class);

    assertNotNull(response.getId());
    assertEquals(request.getBusinessUnitCode(), response.getBusinessUnitCode());
    assertEquals(request.getLocation(), response.getLocation());
    assertEquals(capacity, response.getCapacity());
    assertEquals(stock, response.getStock());
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              var stored = repository.findById(Long.valueOf(response.getId()));
              assertNotNull(stored);
              assertEquals(request.getBusinessUnitCode(), stored.businessUnitCode);
              assertEquals(request.getLocation(), stored.location);
              assertEquals(capacity, stored.capacity);
              assertEquals(stock, stored.stock);
              assertNotNull(stored.createdAt);
              assertFalse(stored.createdAt.isBefore(before));
              assertFalse(stored.createdAt.isAfter(LocalDateTime.now()));
              assertNull(stored.archivedAt);
            });
  }

  @ParameterizedTest
  @EnumSource(InvalidRequest.class)
  public void rejectsInvalidCreationWithoutAddingRecords(InvalidRequest invalid) {
    var request = request();
    switch (invalid) {
      case BLANK_CODE -> request.setBusinessUnitCode(" ");
      case USED_ACTIVE_CODE -> persistFixture(
              "HTTP.CREATE.NEW",
              10,
              false
      );
      case UNKNOWN_LOCATION -> request.setLocation("UNKNOWN");
      case WAREHOUSE_COUNT_LIMIT -> {
        persistFixture(
                "HTTP.CREATE.COUNT.1",
                10,
                false
        );
        persistFixture(
                "HTTP.CREATE.COUNT.2",
                10,
                false
        );
      }
      case INVALID_CAPACITY -> request.setCapacity(0);
      case INVALID_STOCK -> request.setStock(11);
      case LOCATION_CAPACITY_LIMIT -> persistFixture(
              "HTTP.CREATE.CAPACITY",
              65,
              false
      );
      case MISSING_BODY -> {}
    }
    long countBefore = repository.count();
    var httpRequest = given().contentType("application/json");
    if (invalid == InvalidRequest.MISSING_BODY) {
      httpRequest.body("null");
    } else {
      httpRequest.body(request);
    }
    httpRequest.when().post("/warehouse").then().statusCode(400);

    assertEquals(countBefore, repository.count());
  }

  private Warehouse request() {
    var request = new Warehouse();
    request.setBusinessUnitCode("HTTP.CREATE.NEW");
    request.setLocation("EINDHOVEN-001");
    request.setCapacity(10);
    request.setStock(0);
    return request;
  }

  private void persistFixture(
          String code,
          int capacity,
          boolean archived
  ) {
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              var entity = new DbWarehouse();
              entity.businessUnitCode = code;
              entity.location = "EINDHOVEN-001";
              entity.capacity = capacity;
              entity.stock = 0;
              entity.createdAt = LocalDateTime.of(
                      2026,
                      1,
                      1,
                      0,
                      0
              );
              entity.archivedAt = archived ? entity.createdAt.plusDays(1) : null;
              repository.persist(entity);
            });
  }

  enum InvalidRequest {
    BLANK_CODE,
    USED_ACTIVE_CODE,
    UNKNOWN_LOCATION,
    WAREHOUSE_COUNT_LIMIT,
    INVALID_CAPACITY,
    INVALID_STOCK,
    LOCATION_CAPACITY_LIMIT,
    MISSING_BODY
  }
}
