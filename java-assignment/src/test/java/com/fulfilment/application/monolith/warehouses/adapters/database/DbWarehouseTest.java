package com.fulfilment.application.monolith.warehouses.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class DbWarehouseTest {

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  public void mapsAllPersistedFields(boolean archived) {
    var entity = new DbWarehouse();
    entity.id = 456L;
    entity.businessUnitCode = "UNIT.MAPPING";
    entity.location = "ZWOLLE-002";
    entity.capacity = 20;
    entity.stock = 10;
    entity.createdAt = LocalDateTime.of(
            2026,
            1,
            1,
            0,
            0
    );
    entity.archivedAt = archived ? entity.createdAt.plusDays(1) : null;

    var result = entity.toWarehouse();

    assertEquals(entity.id, result.id);
    assertEquals(entity.businessUnitCode, result.businessUnitCode);
    assertEquals(entity.location, result.location);
    assertEquals(entity.capacity, result.capacity);
    assertEquals(entity.stock, result.stock);
    assertEquals(entity.createdAt, result.createdAt);
    assertEquals(entity.archivedAt, result.archivedAt);
  }
}
