package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.validator.ReplaceValidator;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class ReplaceWarehouseUseCaseTest {
  private final WarehouseStore store = mock(WarehouseStore.class);

  @SuppressWarnings("unchecked")
  private final ReplaceValidator<Warehouse> validator = mock(ReplaceValidator.class);

  private final ReplaceWarehouseUseCase useCase = new ReplaceWarehouseUseCase(store, validator);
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
    doAnswer(
            call -> {
              assertNotNull(data.createdAt);
              data.id = 456L;
              return null;
            })
        .when(store)
        .create(data);
    useCase.replace(data);
    var order = inOrder(store, validator);
    order.verify(store).findByBusinessUnitCode("UNIT");
    order.verify(validator).validateReplaceModel(data, current);

    order.verify(store).update(current);
    assertNotNull(current.archivedAt);
    assertEquals(LocalDateTime.of(
            2026,
            1,
            1,
            0,
            0
    ), current.createdAt);
    order.verify(store).create(data);
    assertEquals(456L, data.id);
    order.verifyNoMoreInteractions();
  }

  @Test
  void validationFailurePreventsWrites() {
    data.businessUnitCode = "UNIT";
    when(store.findByBusinessUnitCode("UNIT")).thenReturn(current);
    var error = new BadRequestException("Invalid");
    doThrow(error).when(validator).validateReplaceModel(data, current);
    assertSame(error, assertThrows(BadRequestException.class, () -> useCase.replace(data)));
    verify(store, never()).update(any());
    verify(store, never()).create(any());
  }

  @Test
  void rejectsMissingActiveBusinessIdentity() {
    data.businessUnitCode = "UNKNOWN";
    assertThrows(NotFoundException.class, () -> useCase.replace(data));
    verify(store, never()).update(any());
    verify(store, never()).create(any());
  }
}
