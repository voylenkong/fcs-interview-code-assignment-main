package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import com.fulfilment.application.monolith.mapper.WarehouseMapper;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import com.warehouse.api.WarehouseResource;
import com.warehouse.api.beans.Warehouse;
import jakarta.enterprise.context.RequestScoped;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import java.util.List;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/warehouse")
@RequestScoped
@Produces("application/json")
@Consumes("application/json")
public class WarehouseResourceImpl implements WarehouseResource {

  private final WarehouseStore warehouseStore;
  private final WarehouseMapper mapper;
  private final CreateWarehouseOperation creation;
  private final ArchiveWarehouseOperation archival;
  private final ReplaceWarehouseOperation replacement;

  /** Supplies the warehouse ports and the shared request/response mapper. */
  public WarehouseResourceImpl(
          WarehouseStore warehouseStore,
          WarehouseMapper mapper,
          CreateWarehouseOperation creation,
          ArchiveWarehouseOperation archival,
          ReplaceWarehouseOperation replacement
  ) {
    this.warehouseStore = warehouseStore;
    this.mapper = mapper;
    this.creation = creation;
    this.archival = archival;
    this.replacement = replacement;
  }

  @Override
  public List<Warehouse> listAllWarehousesUnits() {
    return warehouseStore.getAll().stream().map(mapper::toWarehouseRs).toList();
  }

  @Override
  @POST
  @ResponseStatus(201)
  public Warehouse createANewWarehouseUnit(@NotNull Warehouse data) {
    var warehouse = mapper.toWarehouse(data);
    creation.create(warehouse);
    return mapper.toWarehouseRs(warehouse);
  }

  @Override
  public Warehouse getAWarehouseUnitByID(String id) {
    var warehouse = warehouseStore.findWarehouseById(parseWarehouseId(id));
    if (warehouse == null) {
      throw new NotFoundException("Warehouse with id " + id + " not found.");
    }
    return mapper.toWarehouseRs(warehouse);
  }

  @Override
  public void archiveAWarehouseUnitByID(String id) {
    var warehouse = warehouseStore.findWarehouseById(parseWarehouseId(id));
    if (warehouse == null) {
      throw new NotFoundException("Warehouse with id " + id + " not found.");
    }
    archival.archive(warehouse);
  }

  @Override
  public Warehouse replaceTheCurrentActiveWarehouse(
      String businessUnitCode, @NotNull Warehouse data) {
    var warehouse = mapper.toWarehouse(data);
    if (warehouse == null
        || warehouse.businessUnitCode == null
        || warehouse.businessUnitCode.isBlank()
        || !warehouse.businessUnitCode.equals(businessUnitCode)) {
      throw new BadRequestException("Replacement business unit code must match the path.");
    }
    replacement.replace(warehouse);
    return mapper.toWarehouseRs(warehouse);
  }

  /** Parses a technical identifier and maps malformed input to 404. */
  private Long parseWarehouseId(String id) {
    try {
      return Long.valueOf(id);
    } catch (NumberFormatException exception) {
      throw new NotFoundException("Warehouse with id " + id + " not found.");
    }
  }
}
