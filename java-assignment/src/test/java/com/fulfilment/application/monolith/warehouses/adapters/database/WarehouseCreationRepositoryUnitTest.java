package com.fulfilment.application.monolith.warehouses.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.spy;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class WarehouseCreationRepositoryUnitTest {

  @Test
  public void copiesCreationDataAndReturnsGeneratedId() {
    var repository = spy(new WarehouseRepository());
    doAnswer(
            invocation -> {
              invocation.getArgument(0, DbWarehouse.class).id = 456L;
              return null;
            })
        .when(repository)
        .persist(any(DbWarehouse.class));
    var warehouse = new Warehouse();
    warehouse.businessUnitCode = "UNIT.REPOSITORY";
    warehouse.location = "ZWOLLE-002";
    warehouse.capacity = 20;
    warehouse.stock = 10;
    warehouse.createdAt = LocalDateTime.of(
            2026,
            1,
            1,
            0,
            0
    );

    repository.create(warehouse);

    var entity = ArgumentCaptor.forClass(DbWarehouse.class);
    var order = inOrder(repository);
    order.verify(repository).create(warehouse);
    order.verify(repository).persist(entity.capture());
    assertEquals(456L, warehouse.id);
    assertEquals(warehouse.businessUnitCode, entity.getValue().businessUnitCode);
    assertEquals(warehouse.location, entity.getValue().location);
    assertEquals(warehouse.capacity, entity.getValue().capacity);
    assertEquals(warehouse.stock, entity.getValue().stock);
    assertEquals(warehouse.createdAt, entity.getValue().createdAt);
    assertNull(entity.getValue().archivedAt);
  }
}
