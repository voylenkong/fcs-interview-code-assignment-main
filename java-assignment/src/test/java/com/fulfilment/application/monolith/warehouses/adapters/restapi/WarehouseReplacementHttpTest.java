package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Inject;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** HTTP and database integration checks for replacement, history and transaction rollback. */
@QuarkusTest
public class WarehouseReplacementHttpTest {

  private static final String CODE = "HTTP.REPLACE.MAIN";
  private static final String FAILURE_CODE = "HTTP.REPLACE.ROLLBACK";
  private final LocalDateTime originalCreatedAt = LocalDateTime.of(
          2026,
          1,
          1,
          0,
          0
  );
  @Inject WarehouseRepository repository;
  private Long previousId;
  private Long neighbourId;

  @BeforeEach
  public void persistFullLocation() {
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              previousId = persistVersion(
                      CODE,
                      20,
                      10
              ).id;
              neighbourId = persistVersion(
                      "HTTP.REPLACE.NEIGHBOUR",
                      30,
                      5
              ).id;
            });
  }

  @AfterEach
  public void removeTestVersions() {
    QuarkusTransaction.requiringNew()
        .run(() -> repository.delete("businessUnitCode like ?1", "HTTP.REPLACE.%"));
  }

  @ParameterizedTest
  @ValueSource(ints = {10, 20})
  public void replacesAtFinalLimitsWithNewIdentityAndPreservedHistory(int capacity) {
    var request = request();
    request.setCapacity(capacity);
    request.setId("ignored-client-id");
    var before = LocalDateTime.now().minusSeconds(1);

    var response =
        given()
            .contentType("application/json")
            .body(request)
            .post("/warehouse/" + CODE + "/replacement")
            .then()
            .statusCode(200)
            .extract()
            .as(com.warehouse.api.beans.Warehouse.class);

    assertNotNull(response.getId());
    assertNotEquals(previousId.toString(), response.getId());
    assertEquals(CODE, response.getBusinessUnitCode());
    assertEquals("ZWOLLE-002", response.getLocation());
    assertEquals(10, response.getStock());
    assertEquals(capacity, response.getCapacity());
    given().get("/warehouse/" + previousId).then().statusCode(404);
    given()
        .get("/warehouse")
        .then()
        .statusCode(200)
        .body("findAll { it.businessUnitCode == 'HTTP.REPLACE.MAIN' }.size()", equalTo(1))
        .body("find { it.businessUnitCode == 'HTTP.REPLACE.MAIN' }.id", equalTo(response.getId()));
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              var previous = repository.findById(previousId);
              var replacement = repository.findById(Long.valueOf(response.getId()));
              assertNotNull(previous.archivedAt);
              assertEquals(originalCreatedAt, previous.createdAt);
              assertEquals(20, previous.capacity);
              assertEquals(10, previous.stock);
              assertEquals(CODE, previous.businessUnitCode);
              assertEquals("ZWOLLE-002", previous.location);
              assertNull(replacement.archivedAt);
              assertFalse(replacement.createdAt.isBefore(before));
              assertFalse(replacement.createdAt.isBefore(previous.archivedAt));
              assertNotEquals(previous.createdAt, replacement.createdAt);
              assertEquals(replacement.id, repository.findByBusinessUnitCode(CODE).id);
              assertEquals(2, repository.countActiveByLocation("ZWOLLE-002", null));
              assertEquals(
                  30L + capacity, repository.sumActiveCapacityByLocation("ZWOLLE-002", null));
              var neighbour = repository.findById(neighbourId);
              assertNull(neighbour.archivedAt);
              assertEquals(originalCreatedAt, neighbour.createdAt);
              assertEquals(30, neighbour.capacity);
            });
  }

  @ParameterizedTest
  @EnumSource(Violation.class)
  public void rejectsReplacementWithoutArchivingOrCreating(Violation violation) {
    var request = request();
    String urlCode = CODE;
    int expectedStatus = 400;
    switch (violation) {
      case DIFFERENT_CODE -> request.setBusinessUnitCode("HTTP.REPLACE.OTHER");
      case STOCK_MISMATCH -> request.setStock(9);
      case INSUFFICIENT_CAPACITY -> request.setCapacity(9);
      case CAPACITY_LIMIT -> request.setCapacity(21);
      case COUNT_LIMIT ->
          QuarkusTransaction.requiringNew().run(() -> persistVersion(
                  "HTTP.REPLACE.EXTRA",
                  1,
                  0
          ));
      case UNKNOWN_LOCATION -> {
        request.setLocation("UNKNOWN");
        QuarkusTransaction.requiringNew()
            .run(() -> repository.findById(previousId).location = "UNKNOWN");
      }
      case MISSING_ACTIVE -> {
        urlCode = "HTTP.REPLACE.MISSING";
        request.setBusinessUnitCode(urlCode);
        expectedStatus = 404;
      }
      case ARCHIVED_ONLY -> {
        QuarkusTransaction.requiringNew()
            .run(() -> repository.findById(previousId).archivedAt = originalCreatedAt.plusDays(1));
        expectedStatus = 404;
      }
      case NO_BODY -> {}
    }
    long countBefore = repository.count();
    var archivedBefore = archiveTime();
    var httpRequest = given().contentType("application/json");
    if (violation == Violation.NO_BODY) {
      httpRequest.body("null");
    } else {
      httpRequest.body(request);
    }

    httpRequest.post("/warehouse/" + urlCode + "/replacement").then().statusCode(expectedStatus);

    assertEquals(countBefore, repository.count());
    assertEquals(archivedBefore, archiveTime());
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              var previous = repository.findById(previousId);
              assertEquals(originalCreatedAt, previous.createdAt);
              assertEquals(20, previous.capacity);
              assertEquals(10, previous.stock);
            });
  }

  @Test
  public void movesReplacementToAnotherValidLocationUsingTargetLimits() {
    var request = request();
    request.setLocation("HELMOND-001");
    request.setCapacity(45);
    var response =
        given()
            .contentType("application/json")
            .body(request)
            .post("/warehouse/" + CODE + "/replacement")
            .then()
            .statusCode(200)
            .extract()
            .as(com.warehouse.api.beans.Warehouse.class);
    assertEquals("HELMOND-001", response.getLocation());
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              assertEquals(1, repository.countActiveByLocation("HELMOND-001", null));
              assertEquals(45, repository.sumActiveCapacityByLocation("HELMOND-001", null));
              assertEquals(1, repository.countActiveByLocation("ZWOLLE-002", null));
              assertEquals(30, repository.sumActiveCapacityByLocation("ZWOLLE-002", null));
              assertNotNull(repository.findById(previousId).archivedAt);
            });
  }

  @Test
  public void rollsBackBothArchiveAndInsertWhenCreationFails() {
    QuarkusTransaction.requiringNew()
        .run(() -> repository.findById(previousId).businessUnitCode = FAILURE_CODE);
    var request = request();
    request.setBusinessUnitCode(FAILURE_CODE);
    long countBefore = repository.count();

    given()
        .contentType("application/json")
        .body(request)
        .post("/warehouse/" + FAILURE_CODE + "/replacement")
        .then()
        .statusCode(500);

    assertEquals(countBefore, repository.count());
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              var previous = repository.findById(previousId);
              assertNull(previous.archivedAt);
              assertEquals(originalCreatedAt, previous.createdAt);
              assertEquals(previousId, repository.findByBusinessUnitCode(FAILURE_CODE).id);
              assertEquals(1, repository.count("businessUnitCode", FAILURE_CODE));
            });
  }

  private com.warehouse.api.beans.Warehouse request() {
    var request = new com.warehouse.api.beans.Warehouse();
    request.setBusinessUnitCode(CODE);
    request.setLocation("ZWOLLE-002");
    request.setCapacity(20);
    request.setStock(10);
    return request;
  }

  private DbWarehouse persistVersion(
          String code,
          int capacity,
          int stock
  ) {
    var entity = new DbWarehouse();
    entity.businessUnitCode = code;
    entity.location = "ZWOLLE-002";
    entity.capacity = capacity;
    entity.stock = stock;
    entity.createdAt = originalCreatedAt;
    repository.persist(entity);
    return entity;
  }

  private LocalDateTime archiveTime() {
    return QuarkusTransaction.requiringNew().call(() -> repository.findById(previousId).archivedAt);
  }

  /**
   * Fails only the rollback fixture after a real insert and flush inside the replacement
   * transaction.
   */
  @Alternative
  @Priority(1)
  @ApplicationScoped
  public static class FailingWarehouseRepository extends WarehouseRepository {

    @Override
    public void create(Warehouse warehouse) {
      super.create(warehouse);
      if (FAILURE_CODE.equals(warehouse.businessUnitCode)) {
        flush();
        throw new IllegalStateException("Simulated creation failure after insert");
      }
    }
  }

  enum Violation {
    DIFFERENT_CODE,
    STOCK_MISMATCH,
    INSUFFICIENT_CAPACITY,
    CAPACITY_LIMIT,
    COUNT_LIMIT,
    UNKNOWN_LOCATION,
    MISSING_ACTIVE,
    ARCHIVED_ONLY,
    NO_BODY
  }
}
