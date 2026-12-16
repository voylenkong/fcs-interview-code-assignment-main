package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.mapper.WarehouseMapper;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class WarehouseResourceUnitTest {
  private final WarehouseStore store = mock(WarehouseStore.class);
  private final WarehouseMapper mapper = mock(WarehouseMapper.class);
  private final CreateWarehouseOperation creation = mock(CreateWarehouseOperation.class);
  private final ReplaceWarehouseOperation replacement = mock(ReplaceWarehouseOperation.class);
  private final ArchiveWarehouseOperation archival = mock(ArchiveWarehouseOperation.class);
  private final WarehouseResourceImpl resource =
      new WarehouseResourceImpl(
              store,
              mapper,
              creation,
              archival,
              replacement
      );

  @Test
  void mapsCreationThroughCreationPort() {
    var request = new com.warehouse.api.beans.Warehouse();
    var domain = new Warehouse();
    var response = new com.warehouse.api.beans.Warehouse();
    when(mapper.toWarehouse(request)).thenReturn(domain);
    when(mapper.toWarehouseRs(domain)).thenReturn(response);
    assertSame(response, resource.createANewWarehouseUnit(request));
    var order = inOrder(mapper, creation);
    order.verify(mapper).toWarehouse(request);
    order.verify(creation).create(domain);
    order.verify(mapper).toWarehouseRs(domain);
  }

  @Test
  void mapsReplacementThroughReplacementPort() {
    var request = new com.warehouse.api.beans.Warehouse();
    var domain = new Warehouse();
    domain.businessUnitCode = "UNIT";
    var response = new com.warehouse.api.beans.Warehouse();
    when(mapper.toWarehouse(request)).thenReturn(domain);
    when(mapper.toWarehouseRs(domain)).thenReturn(response);
    assertSame(response, resource.replaceTheCurrentActiveWarehouse("UNIT", request));
    verify(replacement).replace(domain);
    verifyNoInteractions(
            creation,
            archival,
            store
    );
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "OTHER"})
  void rejectsAbsentOrMismatchedReplacementBodyCode(String code) {
    var request = new com.warehouse.api.beans.Warehouse();
    var domain = new Warehouse();
    domain.businessUnitCode = code;
    when(mapper.toWarehouse(request)).thenReturn(domain);
    assertThrows(
        BadRequestException.class,
        () -> resource.replaceTheCurrentActiveWarehouse("UNIT", request));
    verifyNoInteractions(replacement);
  }

  @Test
  void mapsOnlyStorageListUsingMapper() {
    var domain = new Warehouse();
    var response = new com.warehouse.api.beans.Warehouse();
    when(store.getAll()).thenReturn(List.of(domain));
    when(mapper.toWarehouseRs(domain)).thenReturn(response);
    assertEquals(List.of(response), resource.listAllWarehousesUnits());
  }

  @Test
  void readsAndArchivesRecordFoundByTechnicalId() {
    var domain = new Warehouse();
    var response = new com.warehouse.api.beans.Warehouse();
    when(store.findWarehouseById(456L)).thenReturn(domain);
    when(mapper.toWarehouseRs(domain)).thenReturn(response);
    assertSame(response, resource.getAWarehouseUnitByID("456"));
    resource.archiveAWarehouseUnitByID("456");
    verify(archival).archive(domain);
  }

  @ParameterizedTest
  @ValueSource(strings = {"invalid", "0", "-1", "9223372036854775807"})
  void missingOrInvalidIdReturnsNotFound(String id) {
    assertThrows(NotFoundException.class, () -> resource.getAWarehouseUnitByID(id));
    assertThrows(NotFoundException.class, () -> resource.archiveAWarehouseUnitByID(id));
    verifyNoInteractions(archival);
  }
}
