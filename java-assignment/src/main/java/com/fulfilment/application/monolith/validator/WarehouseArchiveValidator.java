package com.fulfilment.application.monolith.validator;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;

/** Validates warehouse archive data using shared warehouse rules. */
@ApplicationScoped
public class WarehouseArchiveValidator extends AbstractWarehouseValidator
    implements ArchiveValidator<Warehouse> {

  /** Supplies the ports needed by shared validation checks. */
  public WarehouseArchiveValidator(
      WarehouseStore warehouseStore, LocationResolver locationResolver) {
    super(warehouseStore, locationResolver);
  }

  @Override
  public void validateArchiveModel(Warehouse model) {
    var errors = new ArrayList<String>();
    validateBusinessUnitCodeRequired(model, errors);
    throwIfHasErrors(errors);
  }
}
