package com.fulfilment.application.monolith.warehouses.adapters.database;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WarehouseReadArchiveRepositoryUnitTest {
  private final WarehouseRepository repository = spy(new WarehouseRepository());

  @SuppressWarnings("unchecked")
  private final PanacheQuery<DbWarehouse> query = mock(PanacheQuery.class);

  @Test
  void mapsActiveListUsingEntityMapper() {
    var entity = mock(DbWarehouse.class);
    var domain = new Warehouse();
    when(entity.toWarehouse()).thenReturn(domain);
    doReturn(List.of(entity)).when(repository).list("archivedAt is null");
    assertEquals(List.of(domain), repository.getAll());
    verify(entity).toWarehouse();
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void mapsActiveLookupByIdOrCode(boolean found) {
    var entity = mock(DbWarehouse.class);
    var domain = new Warehouse();
    when(entity.toWarehouse()).thenReturn(domain);
    when(query.firstResult()).thenReturn(found ? entity : null);
    doReturn(query).when(repository).find("id = ?1 and archivedAt is null", 456L);
    doReturn(query).when(repository).find("businessUnitCode = ?1 and archivedAt is null", "UNIT");
    assertSame(found ? domain : null, repository.findWarehouseById(456L));
    assertSame(found ? domain : null, repository.findByBusinessUnitCode("UNIT"));
  }

  @Test
  void updatesActiveBusinessCodeAndPreservesIdAndCreationTime() {
    var entity = new DbWarehouse();
    entity.id = 456L;
    entity.createdAt = LocalDateTime.of(
            2026,
            1,
            1,
            0,
            0
    );
    when(query.firstResult()).thenReturn(entity);
    doReturn(query).when(repository).find("businessUnitCode = ?1 and archivedAt is null", "UNIT");
    var data = new Warehouse();
    data.businessUnitCode = "UNIT";
    data.id = 999L;
    data.createdAt = LocalDateTime.now();
    data.location = "HELMOND-001";
    data.capacity = 20;
    data.stock = 10;
    data.archivedAt = LocalDateTime.now();
    repository.update(data);
    assertEquals(456L, entity.id);
    assertEquals(LocalDateTime.of(
            2026,
            1,
            1,
            0,
            0
    ), entity.createdAt);
    assertEquals(data.location, entity.location);
    assertEquals(data.capacity, entity.capacity);
    assertEquals(data.stock, entity.stock);
    assertEquals(data.archivedAt, entity.archivedAt);
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void removesActiveRecordByBusinessCodeWithOptionalTimestamp(boolean supplied) {
    var entity = new DbWarehouse();
    when(query.firstResult()).thenReturn(entity);
    doReturn(query).when(repository).find("businessUnitCode = ?1 and archivedAt is null", "UNIT");
    var data = new Warehouse();
    data.businessUnitCode = "UNIT";
    data.archivedAt = supplied ? LocalDateTime.of(
            2026,
            1,
            1,
            0,
            0
    ) : null;
    var before = LocalDateTime.now();
    repository.remove(data);
    if (supplied) {
      assertEquals(data.archivedAt, entity.archivedAt);
    } else {
      assertFalse(entity.archivedAt.isBefore(before));
    }
  }

  @Test
  void missingActiveRecordLeavesUpdatesAndRemovalAsNoOps() {
    doReturn(query).when(repository).find("businessUnitCode = ?1 and archivedAt is null", "UNIT");
    var data = new Warehouse();
    data.businessUnitCode = "UNIT";
    assertDoesNotThrow(() -> repository.update(data));
    assertDoesNotThrow(() -> repository.remove(data));
  }
}
