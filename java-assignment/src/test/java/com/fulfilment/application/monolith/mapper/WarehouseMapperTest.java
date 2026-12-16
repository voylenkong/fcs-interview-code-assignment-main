package com.fulfilment.application.monolith.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class WarehouseMapperTest {
  private final WarehouseMapper mapper = new WarehouseMapperImpl();

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = "456")
  void mapsBusinessFieldsAndIgnoresClientId(String clientId) {
    var request = new com.warehouse.api.beans.Warehouse();
    request.setId(clientId);
    request.setBusinessUnitCode("UNIT");
    request.setLocation("ZWOLLE-002");
    request.setCapacity(20);
    request.setStock(10);
    var result = mapper.toWarehouse(request);
    assertNull(result.id);
    assertNull(result.createdAt);
    assertNull(result.archivedAt);
    assertEquals("UNIT", result.businessUnitCode);
    assertEquals("ZWOLLE-002", result.location);
    assertEquals(20, result.capacity);
    assertEquals(10, result.stock);
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(longs = 456)
  void mapsResponseWithNullableId(Long id) {
    var source = new Warehouse();
    source.id = id;
    source.businessUnitCode = "UNIT";
    source.location = "ZWOLLE-002";
    source.capacity = 20;
    source.stock = 10;
    var result = mapper.toWarehouseRs(source);
    assertEquals(id == null ? null : id.toString(), result.getId());
    assertEquals(source.businessUnitCode, result.getBusinessUnitCode());
    assertEquals(source.location, result.getLocation());
    assertEquals(source.capacity, result.getCapacity());
    assertEquals(source.stock, result.getStock());
  }

  @Test
  void preservesNullModels() {
    assertNull(mapper.toWarehouse(null));
    assertNull(mapper.toWarehouseRs(null));
  }
}
