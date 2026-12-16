package com.fulfilment.application.monolith.warehouses.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@QuarkusTest
class WarehouseReadArchivePersistenceTest {
  @Inject WarehouseRepository repository;

  @Test
  @TestTransaction
  void hidesHistoryAndFindsOnlyActiveVersion() {
    var old = persist(true);
    var active = persist(false);
    repository.flush();
    repository.getEntityManager().clear();
    assertNull(repository.findWarehouseById(old.id));
    assertNull(repository.findWarehouseById(Long.MAX_VALUE));
    assertEquals(active.id, repository.findWarehouseById(active.id).id);
    assertEquals(active.id, repository.findByBusinessUnitCode(active.businessUnitCode).id);
    assertEquals(
        1,
        repository.getAll().stream()
            .filter(w -> active.businessUnitCode.equals(w.businessUnitCode))
            .count());
  }

  @Test
  @TestTransaction
  void updatesActiveVersionAndPreservesArchivedHistoryAndCreationTime() {
    var history = persist(true);
    var active = persist(false);
    repository.flush();
    var update = new Warehouse();
    update.businessUnitCode = active.businessUnitCode;
    update.createdAt = LocalDateTime.now();
    update.location = "HELMOND-001";
    update.capacity = 30;
    update.stock = 15;
    update.archivedAt = LocalDateTime.of(
            2026,
            2,
            1,
            0,
            0
    );
    repository.update(update);
    repository.flush();
    repository.getEntityManager().clear();
    var stored = repository.findById(active.id);
    assertEquals(active.createdAt, stored.createdAt);
    assertEquals(active.id, stored.id);
    assertEquals(update.location, stored.location);
    assertEquals(update.capacity, stored.capacity);
    assertEquals(update.stock, stored.stock);
    assertEquals(update.archivedAt, stored.archivedAt);
    assertEquals(history.archivedAt, repository.findById(history.id).archivedAt);
    assertNull(repository.findWarehouseById(active.id));
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = "2026-02-01T00:00:00")
  @TestTransaction
  void removesByBusinessCodeAndLeavesHistoryUntouched(LocalDateTime time) {
    var history = persist(true);
    var active = persist(false);
    repository.flush();
    var request = new Warehouse();
    request.businessUnitCode = active.businessUnitCode;
    request.archivedAt = time;
    repository.remove(request);
    repository.flush();
    repository.getEntityManager().clear();
    var stored = repository.findById(active.id);
    assertNotNull(stored.archivedAt);
    if (time != null) {
      assertEquals(time, stored.archivedAt);
    }
    assertEquals(active.createdAt, stored.createdAt);
    assertEquals(history.archivedAt, repository.findById(history.id).archivedAt);
  }

  private DbWarehouse persist(boolean archived) {
    var entity = new DbWarehouse();
    entity.businessUnitCode = "TEST.READ.ARCHIVE";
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
    repository.persist(entity);
    return entity;
  }
}
