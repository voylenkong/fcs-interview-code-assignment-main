package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.validator.ReplaceValidator;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;
import java.time.LocalDateTime;

@ApplicationScoped
public class ReplaceWarehouseUseCase implements ReplaceWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final ReplaceValidator<Warehouse> validator;

  public ReplaceWarehouseUseCase(WarehouseStore warehouseStore, ReplaceValidator<Warehouse> validator) {
    this.warehouseStore = warehouseStore;
    this.validator = validator;
  }

  @Override
  @Transactional
  public void replace(Warehouse warehouse) {
    var current = warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode);
    if (current == null) {
      throw new NotFoundException("Active warehouse not found.");
    }
    validator.validateReplaceModel(warehouse, current);
    current.archivedAt = LocalDateTime.now();
    warehouseStore.update(current);
    warehouse.createdAt = LocalDateTime.now();
    warehouse.archivedAt = null;
    warehouseStore.create(warehouse);
  }
}
