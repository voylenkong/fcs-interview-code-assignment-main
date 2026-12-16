package com.fulfilment.application.monolith.validator;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;

/** Validates warehouse replace data using shared warehouse rules. */
@ApplicationScoped
public class WarehouseReplaceValidator extends AbstractWarehouseValidator
    implements ReplaceValidator<Warehouse> {

  /** Supplies the ports needed by shared validation checks. */
  public WarehouseReplaceValidator(
      WarehouseStore warehouseStore, LocationResolver locationResolver) {
    super(warehouseStore, locationResolver);
  }

  @Override
  public void validateReplaceModel(Warehouse model, Warehouse current) {
    var errors = new ArrayList<String>();
    validateBusinessUnitCodeRequired(model, errors);
    var location = validateLocation(model, errors);
    validateCapacity(
            model,
            location,
            errors,
            true
    );
    validateStock(model, errors);
    validateReplacementStock(
            model,
            current,
            errors
    );
    validateArchivedAt(model, errors);
    throwIfHasErrors(errors);
  }
}
