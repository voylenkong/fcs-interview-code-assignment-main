package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** HTTP and database integration checks for warehouse lookup and idempotent soft archival. */
@QuarkusTest
public class WarehouseReadArchiveHttpTest {

  @Inject WarehouseRepository repository;
  private Long warehouseId;
  private final LocalDateTime createdAt = LocalDateTime.of(
          2026,
          1,
          1,
          0,
          0
  );

  @BeforeEach
  public void persistTestWarehouse() {
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              var entity = new DbWarehouse();
              entity.businessUnitCode = "HTTP.READ.ARCHIVE";
              entity.location = "HELMOND-001";
              entity.capacity = 20;
              entity.stock = 10;
              entity.createdAt = createdAt;
              repository.persist(entity);
              warehouseId = entity.id;
            });
  }

  @AfterEach
  public void removeTestWarehouse() {
    QuarkusTransaction.requiringNew().run(() -> repository.deleteById(warehouseId));
  }

  @Test
  public void archivesNonEmptyWarehousePreservesHistoryAndReleasesLocationLimits() {
    given()
        .get("/warehouse/" + warehouseId)
        .then()
        .statusCode(200)
        .body("id", equalTo(warehouseId.toString()))
        .body("stock", equalTo(10));
    given().delete("/warehouse/" + warehouseId).then().statusCode(204);
    var firstArchiveTime = storedArchiveTime();
    assertNotNull(firstArchiveTime);

    given().delete("/warehouse/" + warehouseId).then().statusCode(404);

    assertEquals(firstArchiveTime, storedArchiveTime());
    given().get("/warehouse/" + warehouseId).then().statusCode(404);
    given()
        .get("/warehouse")
        .then()
        .statusCode(200)
        .body("findAll { it.businessUnitCode == 'HTTP.READ.ARCHIVE' }.size()", equalTo(0));
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              var entity = repository.findById(warehouseId);
              assertEquals(createdAt, entity.createdAt);
              assertEquals(warehouseId, entity.id);
              assertEquals(20, entity.capacity);
              assertEquals(10, entity.stock);
              assertEquals(0, repository.countActiveByLocation("HELMOND-001", null));
              assertEquals(0, repository.sumActiveCapacityByLocation("HELMOND-001", null));
            });
  }

  @ParameterizedTest
  @CsvSource({
    "GET, invalid, 404",
    "DELETE, invalid, 404",
    "GET, 9223372036854775807, 404",
    "DELETE, 9223372036854775807, 404"
  })
  public void rejectsInvalidOrMissingIdsWithoutChangingStorage(
          String method,
          String id,
          int status
  ) {
    var countBefore = repository.count();
    var archiveBefore = storedArchiveTime();

    given().request(method, "/warehouse/" + id).then().statusCode(status);

    assertEquals(countBefore, repository.count());
    assertEquals(archiveBefore, storedArchiveTime());
  }

  private LocalDateTime storedArchiveTime() {
    return QuarkusTransaction.requiringNew()
        .call(() -> repository.findById(warehouseId).archivedAt);
  }
}
