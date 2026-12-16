package com.fulfilment.application.monolith.validator;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.ws.rs.BadRequestException;
import java.util.List;

/** Shared checks for warehouse operations, collecting all applicable validation errors. */
abstract class AbstractWarehouseValidator {

  protected final WarehouseStore warehouseStore;
  private final LocationResolver locationResolver;

  /** Allows CDI to construct client proxies for the application-scoped subclasses. */
  protected AbstractWarehouseValidator() {
    this(null, null);
  }

  /** Supplies the storage and location lookup ports used by the operation validators. */
  protected AbstractWarehouseValidator(
      WarehouseStore warehouseStore, LocationResolver locationResolver) {
    this.warehouseStore = warehouseStore;
    this.locationResolver = locationResolver;
  }

  /** Requires request data and a non-blank business unit code. */
  protected void validateBusinessUnitCodeRequired(Warehouse warehouse, List<String> errors) {
    if (warehouse == null) {
      errors.add("Warehouse request body is required.");
    } else if (warehouse.businessUnitCode == null || warehouse.businessUnitCode.isBlank()) {
      errors.add("Business unit code is required.");
    }
  }

  /**
   * Rejects a code already assigned to an active warehouse; archived history does not block
   * creation.
   */
  protected void validateBusinessUnitCodeDoesNotExist(Warehouse warehouse, List<String> errors) {
    if (warehouse != null
        && warehouse.businessUnitCode != null
        && !warehouse.businessUnitCode.isBlank()
        && warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode) != null) {
      errors.add(
          "Warehouse with business unit code " + warehouse.businessUnitCode + " already exists.");
    }
  }

  /** Resolves the proposed location once and shares the result with the capacity checks. */
  protected Location validateLocation(Warehouse warehouse, List<String> errors) {
    if (warehouse == null) {
      return null;
    }
    if (warehouse.location == null || warehouse.location.isBlank()) {
      errors.add("Location is required.");
      return null;
    }
    var location = locationResolver.resolveByIdentifier(warehouse.location);
    if (location == null) {
      errors.add("Location " + warehouse.location + " does not exist.");
    }
    return location;
  }

  /** Checks fields and SQL totals, excluding the current business identity during replacement. */
  protected void validateCapacity(
          Warehouse warehouse,
          Location location,
          List<String> errors,
          boolean excludeCurrentWarehouse
  ) {
    if (warehouse == null) {
      return;
    }
    if (warehouse.capacity == null || warehouse.capacity <= 0) {
      errors.add("Capacity must be greater than zero.");
    }
    if (location != null) {
      String excludedCode = excludeCurrentWarehouse ? warehouse.businessUnitCode : null;
      if (warehouseStore.countActiveByLocation(warehouse.location, excludedCode)
          >= location.maxNumberOfWarehouses) {
        errors.add("Maximum number of warehouses reached for location.");
      }
      long usedCapacity =
          warehouseStore.sumActiveCapacityByLocation(warehouse.location, excludedCode);
      if (warehouse.capacity != null && usedCapacity + warehouse.capacity > location.maxCapacity) {
        errors.add("Warehouse capacity exceeds maximum capacity for location.");
      }
    }
    if (warehouse.stock != null
        && warehouse.capacity != null
        && warehouse.stock > warehouse.capacity) {
      errors.add("Warehouse capacity cannot handle the informed stock.");
    }
  }

  /** Requires non-negative stock. */
  protected void validateStock(Warehouse warehouse, List<String> errors) {
    if (warehouse != null && (warehouse.stock == null || warehouse.stock < 0)) {
      errors.add("Stock must be zero or greater.");
    }
  }

  /** Compares replacement stock with the version already found by the use case. */
  protected void validateReplacementStock(
          Warehouse warehouse,
          Warehouse current,
          List<String> errors
  ) {
    if (warehouse != null
        && current != null
        && warehouse.stock != null
        && !warehouse.stock.equals(current.stock)) {
      errors.add("Replacement warehouse stock must match current warehouse stock.");
    }
  }

  /** Requires new versions to be active. */
  protected void validateArchivedAt(Warehouse warehouse, List<String> errors) {
    if (warehouse != null && warehouse.archivedAt != null) {
      errors.add("ArchivedAt date should be empty.");
    }
  }

  /** Reports all collected violations together. */
  protected void throwIfHasErrors(List<String> errors) {
    if (!errors.isEmpty()) {
      throw new BadRequestException("Validation error. List errors = " + errors + ".");
    }
  }
}
