package com.fulfilment.application.monolith.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.ws.rs.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WarehouseReplaceValidatorTest {
  private final WarehouseStore store = mock(WarehouseStore.class);
  private final LocationResolver resolver = mock(LocationResolver.class);
  private final WarehouseReplaceValidator validator =
      new WarehouseReplaceValidator(store, resolver);

  @Test
  void permitsDifferentLocationAndExcludesBusinessCodeFromTargetTotals() {
    var replacement = data();
    var current = data();
    current.location = "HELMOND-001";
    when(store.countActiveByLocation(replacement.location, replacement.businessUnitCode))
        .thenReturn(1L);
    when(store.sumActiveCapacityByLocation(replacement.location, replacement.businessUnitCode))
        .thenReturn(40L);
    assertDoesNotThrow(() -> validator.validateReplaceModel(replacement, current));
    verify(resolver).resolveByIdentifier(replacement.location);
    verifyNoMoreInteractions(resolver);
    verify(store).countActiveByLocation(replacement.location, replacement.businessUnitCode);
    verify(store).sumActiveCapacityByLocation(replacement.location, replacement.businessUnitCode);
    verifyNoMoreInteractions(store);
  }

  @ParameterizedTest
  @CsvSource(
      value = {"9,10", "10,9", "10,11", "10,null", "null,10"},
      nullValues = "null")
  void rejectsStockMismatchOrInsufficientCapacity(Integer capacity, Integer stock) {
    var replacement = data();
    replacement.capacity = capacity;
    replacement.stock = stock;
    assertThrows(
        BadRequestException.class, () -> validator.validateReplaceModel(replacement, data()));
  }

  @ParameterizedTest
  @CsvSource({"2,0", "0,41"})
  void rejectsTargetLocationLimitsAfterExclusion(long count, long capacity) {
    var replacement = data();
    when(store.countActiveByLocation(replacement.location, replacement.businessUnitCode))
        .thenReturn(count);
    when(store.sumActiveCapacityByLocation(replacement.location, replacement.businessUnitCode))
        .thenReturn(capacity);
    assertThrows(
        BadRequestException.class, () -> validator.validateReplaceModel(replacement, data()));
  }

  private Warehouse data() {
    var data = new Warehouse();
    data.businessUnitCode = "UNIT.REPLACE";
    data.location = "ZWOLLE-002";
    data.capacity = 10;
    data.stock = 10;
    when(resolver.resolveByIdentifier(data.location))
        .thenReturn(new Location(
                data.location,
                2,
                50
        ));
    return data;
  }
}
