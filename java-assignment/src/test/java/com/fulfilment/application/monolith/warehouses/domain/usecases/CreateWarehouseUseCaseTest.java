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

import com.fulfilment.application.monolith.validator.CreateValidator;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.ws.rs.BadRequestException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class CreateWarehouseUseCaseTest {
  private final WarehouseStore store = mock(WarehouseStore.class);

  @SuppressWarnings("unchecked")
  private final CreateValidator<Warehouse> validator = mock(CreateValidator.class);

  private final CreateWarehouseUseCase useCase = new CreateWarehouseUseCase(store, validator);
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

    doAnswer(
            call -> {
              assertNotNull(data.createdAt);
              data.id = 456L;
              return null;
            })
        .when(store)
        .create(data);
    useCase.create(data);
    var order = inOrder(store, validator);

    order.verify(validator).validateCreateModel(data);

    order.verify(store).create(data);
    assertEquals(456L, data.id);
    order.verifyNoMoreInteractions();
  }

  @Test
  void validationFailurePreventsWrites() {
    data.businessUnitCode = "UNIT";

    var error = new BadRequestException("Invalid");
    doThrow(error).when(validator).validateCreateModel(data);
    assertSame(error, assertThrows(BadRequestException.class, () -> useCase.create(data)));
    verify(store, never()).update(any());
    verify(store, never()).create(any());
  }
}
