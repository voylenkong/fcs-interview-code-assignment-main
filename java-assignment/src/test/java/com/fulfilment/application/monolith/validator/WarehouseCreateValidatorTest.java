package com.fulfilment.application.monolith.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class WarehouseCreateValidatorTest {
  private final WarehouseStore store = mock(WarehouseStore.class);
  private final LocationResolver resolver = mock(LocationResolver.class);
  private final WarehouseCreateValidator validator = new WarehouseCreateValidator(store, resolver);

  @ParameterizedTest
  @CsvSource(
      value = {"null,10", "0,0", "-1,0", "20,null", "20,-1", "20,21"},
      nullValues = "null")
  void rejectsInvalidCapacityOrStock(Integer capacity, Integer stock) {
    var data = warehouse();
    data.capacity = capacity;
    data.stock = stock;
    assertThrows(BadRequestException.class, () -> validator.validateCreateModel(data));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 20})
  void acceptsBoundaryAndResolvesLocationOnce(int stock) {
    var data = warehouse();
    data.stock = stock;
    when(store.countActiveByLocation(data.location, null)).thenReturn(1L);
    when(store.sumActiveCapacityByLocation(data.location, null)).thenReturn(30L);
    assertDoesNotThrow(() -> validator.validateCreateModel(data));
    verify(resolver).resolveByIdentifier(data.location);
    verifyNoMoreInteractions(resolver);
    verify(store).findByBusinessUnitCode(data.businessUnitCode);
    verify(store).countActiveByLocation(data.location, null);
    verify(store).sumActiveCapacityByLocation(data.location, null);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = " ")
  void rejectsMissingLocationWithoutResolvingIt(String location) {
    var data = warehouse();
    data.location = location;

    var error = assertThrows(BadRequestException.class, () -> validator.validateCreateModel(data));

    assertTrue(error.getMessage().contains("Location is required"));
    verifyNoInteractions(resolver);
    verify(store, never()).countActiveByLocation(any(), any());
    verify(store, never()).sumActiveCapacityByLocation(any(), any());
  }

  @Test
  void collectsIndependentErrorsInsteadOfStoppingAtFirstViolation() {
    var data = warehouse();
    data.businessUnitCode = " ";
    data.location = "UNKNOWN";
    data.capacity = 0;
    data.stock = -1;
    var error = assertThrows(BadRequestException.class, () -> validator.validateCreateModel(data));
    assertTrue(error.getMessage().contains("Business unit code is required"));
    assertTrue(error.getMessage().contains("does not exist"));
    assertTrue(error.getMessage().contains("Capacity must"));
    assertTrue(error.getMessage().contains("Stock must"));
  }

  @Test
  void rejectsActiveDuplicate() {
    var data = warehouse();
    when(store.findByBusinessUnitCode(data.businessUnitCode)).thenReturn(new Warehouse());
    assertThrows(BadRequestException.class, () -> validator.validateCreateModel(data));
  }

  @ParameterizedTest
  @CsvSource({"2,0", "0,31"})
  void rejectsLocationLimits(long count, long capacity) {
    var data = warehouse();
    when(store.countActiveByLocation(data.location, null)).thenReturn(count);
    when(store.sumActiveCapacityByLocation(data.location, null)).thenReturn(capacity);
    assertThrows(BadRequestException.class, () -> validator.validateCreateModel(data));
  }

  @Test
  void rejectsMissingBodyWithoutAccessingPorts() {
    assertThrows(BadRequestException.class, () -> validator.validateCreateModel(null));
    verifyNoInteractions(store, resolver);
  }

  @Test
  void rejectsArchivedNewVersion() {
    var data = warehouse();
    data.archivedAt = java.time.LocalDateTime.now();
    assertThrows(BadRequestException.class, () -> validator.validateCreateModel(data));
  }

  private Warehouse warehouse() {
    var data = new Warehouse();
    data.businessUnitCode = "UNIT.CREATE";
    data.location = "ZWOLLE-002";
    data.capacity = 20;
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
