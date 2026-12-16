package com.fulfilment.application.monolith.warehouses.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** Integration checks for filtering active warehouses by location in the database. */
@QuarkusTest
public class WarehouseActiveCountPersistenceTest {

  @Inject WarehouseRepository repository;

  @Test
  @TestTransaction
  public void countsOnlyActiveWarehousesAtRequestedLocation() {
    persistWarehouse(
            "COUNT.ACTIVE.1",
            "COUNT-001",
            false
    );
    persistWarehouse(
            "COUNT.ACTIVE.2",
            "COUNT-001",
            false
    );
    persistWarehouse(
            "COUNT.ARCHIVED",
            "COUNT-001",
            true
    );
    persistWarehouse(
            "COUNT.OTHER",
            "COUNT-002",
            false
    );
    persistWarehouse(
            "COUNT.ONLY.ARCHIVED",
            "COUNT-003",
            true
    );
    repository.flush();
    repository.getEntityManager().clear();

    assertEquals(2, repository.countActiveByLocation("COUNT-001", null));
    assertEquals(1, repository.countActiveByLocation("COUNT-001", "COUNT.ACTIVE.1"));
    assertEquals(0, repository.countActiveByLocation("COUNT-003", null));
    assertEquals(0, repository.countActiveByLocation("COUNT-MISSING", null));
  }

  private void persistWarehouse(
          String code,
          String location,
          boolean archived
  ) {
    var warehouse = new DbWarehouse();
    warehouse.businessUnitCode = code;
    warehouse.location = location;
    warehouse.capacity = 20;
    warehouse.stock = 10;
    warehouse.createdAt = LocalDateTime.of(
            2026,
            1,
            1,
            0,
            0
    );
    warehouse.archivedAt = archived ? warehouse.createdAt.plusDays(1) : null;
    repository.persist(warehouse);
  }
}
