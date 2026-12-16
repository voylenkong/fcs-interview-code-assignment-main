package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.validator.CreateValidator;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;

@ApplicationScoped
public class CreateWarehouseUseCase implements CreateWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final CreateValidator<Warehouse> validator;

  public CreateWarehouseUseCase(WarehouseStore warehouseStore, CreateValidator<Warehouse> validator) {
    this.warehouseStore = warehouseStore;
    this.validator = validator;
  }

  @Override
  @Transactional
  public void create(Warehouse warehouse) {
    validator.validateCreateModel(warehouse);
    warehouse.createdAt = LocalDateTime.now();
    warehouseStore.create(warehouse);
  }
}
