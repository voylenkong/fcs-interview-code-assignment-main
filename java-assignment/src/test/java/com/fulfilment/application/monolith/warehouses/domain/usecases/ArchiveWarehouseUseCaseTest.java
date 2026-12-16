package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.validator.ArchiveValidator;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class ArchiveWarehouseUseCaseTest {
  private final WarehouseStore store = mock(WarehouseStore.class);

  @SuppressWarnings("unchecked")
  private final ArchiveValidator<Warehouse> validator = mock(ArchiveValidator.class);

  private final ArchiveWarehouseUseCase useCase = new ArchiveWarehouseUseCase(store, validator);
  private final Warehouse data = new Warehouse();
  private final Warehouse current = new Warehouse();

  @Test
  void validatesAndPerformsWritesInOrder() {
    data.businessUnitCode = "UNIT";
    current.createdAt = LocalDateTime.of(
            2026,
            1,
            1,
            0,
            0
    );
    when(store.findByBusinessUnitCode("UNIT")).thenReturn(current);

    useCase.archive(data);
    var order = inOrder(store, validator);

    order.verify(validator).validateArchiveModel(data);
    order.verify(store).findByBusinessUnitCode("UNIT");
    order.verify(store).update(current);
    assertNotNull(current.archivedAt);
    assertEquals(LocalDateTime.of(
            2026,
            1,
            1,
            0,
            0
    ), current.createdAt);

    order.verifyNoMoreInteractions();
  }

  @Test
  void validationFailurePreventsWrites() {
    data.businessUnitCode = "UNIT";
    when(store.findByBusinessUnitCode("UNIT")).thenReturn(current);
    var error = new BadRequestException("Invalid");
    doThrow(error).when(validator).validateArchiveModel(data);
    assertSame(error, assertThrows(BadRequestException.class, () -> useCase.archive(data)));
    verify(store, never()).update(any());
    verify(store, never()).create(any());
  }

  @Test
  void rejectsMissingActiveBusinessIdentity() {
    data.businessUnitCode = "UNKNOWN";
    assertThrows(NotFoundException.class, () -> useCase.archive(data));
    verify(store, never()).update(any());
    verify(store, never()).create(any());
  }
}
