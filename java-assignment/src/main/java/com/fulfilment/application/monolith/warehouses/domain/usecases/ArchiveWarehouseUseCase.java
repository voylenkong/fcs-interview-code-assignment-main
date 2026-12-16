package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.validator.ArchiveValidator;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;
import java.time.LocalDateTime;

@ApplicationScoped
public class ArchiveWarehouseUseCase implements ArchiveWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final ArchiveValidator<Warehouse> validator;

  public ArchiveWarehouseUseCase(WarehouseStore warehouseStore, ArchiveValidator<Warehouse> validator) {
    this.warehouseStore = warehouseStore;
    this.validator = validator;
  }

  @Override
  @Transactional
  public void archive(Warehouse warehouse) {
    validator.validateArchiveModel(warehouse);
    var current = warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode);
    if (current == null) {
      throw new NotFoundException("Active warehouse not found.");
    }
    current.archivedAt = LocalDateTime.now();
    warehouseStore.update(current);
  }
}
