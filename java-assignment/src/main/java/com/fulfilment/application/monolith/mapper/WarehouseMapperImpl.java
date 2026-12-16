package com.fulfilment.application.monolith.mapper;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class WarehouseMapperImpl implements WarehouseMapper {

  @Override
  public Warehouse toWarehouse(com.warehouse.api.beans.Warehouse request) {
    if (request == null) {
      return null;
    }
    var warehouse = new Warehouse();
    warehouse.businessUnitCode = request.getBusinessUnitCode();
    warehouse.location = request.getLocation();
    warehouse.capacity = request.getCapacity();
    warehouse.stock = request.getStock();
    return warehouse;
  }

  @Override
  public com.warehouse.api.beans.Warehouse toWarehouseRs(Warehouse warehouse) {
    if (warehouse == null) {
      return null;
    }
    var response = new com.warehouse.api.beans.Warehouse();
    response.setId(warehouse.id == null ? null : warehouse.id.toString());
    response.setBusinessUnitCode(warehouse.businessUnitCode);
    response.setLocation(warehouse.location);
    response.setCapacity(warehouse.capacity);
    response.setStock(warehouse.stock);
    return response;
  }
}
