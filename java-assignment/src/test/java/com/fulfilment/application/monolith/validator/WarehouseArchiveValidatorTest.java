package com.fulfilment.application.monolith.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.ws.rs.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class WarehouseArchiveValidatorTest {
  private final WarehouseStore store = mock(WarehouseStore.class);
  private final LocationResolver resolver = mock(LocationResolver.class);
  private final WarehouseArchiveValidator validator =
      new WarehouseArchiveValidator(store, resolver);

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = " ")
  void rejectsMissingCode(String code) {
    var data = new Warehouse();
    data.businessUnitCode = code;
    assertThrows(BadRequestException.class, () -> validator.validateArchiveModel(data));
    verifyNoInteractions(store, resolver);
  }

  @Test
  void rejectsMissingBody() {
    assertThrows(BadRequestException.class, () -> validator.validateArchiveModel(null));
  }

  @Test
  void acceptsCodeWithoutRequiringEmptyStock() {
    var data = new Warehouse();
    data.businessUnitCode = "UNIT.ARCHIVE";
    data.stock = 10;
    assertDoesNotThrow(() -> validator.validateArchiveModel(data));
    verifyNoInteractions(store, resolver);
  }
}
