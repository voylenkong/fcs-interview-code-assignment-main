package com.fulfilment.application.monolith.warehouses.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** Integration checks for summing active capacity by location in the database. */
@QuarkusTest
public class WarehouseActiveCapacityPersistenceTest {

  @Inject WarehouseRepository repository;

  @Test
  @TestTransaction
  public void sumsOnlyActiveCapacityAtRequestedLocation() {
    persistWarehouse(
            "CAPACITY.ACTIVE.1",
            "CAPACITY-001",
            20,
            false
    );
    persistWarehouse(
            "CAPACITY.ACTIVE.2",
            "CAPACITY-001",
            10,
            false
    );
    persistWarehouse(
            "CAPACITY.ARCHIVED",
            "CAPACITY-001",
            20,
            true
    );
    persistWarehouse(
            "CAPACITY.OTHER",
            "CAPACITY-002",
            30,
            false
    );
    persistWarehouse(
            "CAPACITY.ONLY.ARCHIVED",
            "CAPACITY-003",
            40,
            true
    );
    repository.flush();
    repository.getEntityManager().clear();

    assertEquals(30, repository.sumActiveCapacityByLocation("CAPACITY-001", null));
    assertEquals(10, repository.sumActiveCapacityByLocation("CAPACITY-001", "CAPACITY.ACTIVE.1"));
    assertEquals(0, repository.sumActiveCapacityByLocation("CAPACITY-003", null));
    assertEquals(0, repository.sumActiveCapacityByLocation("CAPACITY-MISSING", null));
  }

  private void persistWarehouse(
          String code,
          String location,
          int capacity,
          boolean archived
  ) {
    var warehouse = new DbWarehouse();
    warehouse.businessUnitCode = code;
    warehouse.location = location;
    warehouse.capacity = capacity;
    warehouse.stock = 0;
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
