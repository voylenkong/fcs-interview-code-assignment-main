package com.fulfilment.application.monolith.validator;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;

/** Validates warehouse create data using shared warehouse rules. */
@ApplicationScoped
public class WarehouseCreateValidator extends AbstractWarehouseValidator
    implements CreateValidator<Warehouse> {

  /** Supplies the ports needed by shared validation checks. */
  public WarehouseCreateValidator(
      WarehouseStore warehouseStore, LocationResolver locationResolver) {
    super(warehouseStore, locationResolver);
  }

  @Override
  public void validateCreateModel(Warehouse model) {
    var errors = new ArrayList<String>();
    validateBusinessUnitCodeRequired(model, errors);
    validateBusinessUnitCodeDoesNotExist(model, errors);
    var location = validateLocation(model, errors);
    validateCapacity(
            model,
            location,
            errors,
            false
    );
    validateStock(model, errors);
    validateArchivedAt(model, errors);
    throwIfHasErrors(errors);
  }
}
