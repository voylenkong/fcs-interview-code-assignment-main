package com.fulfilment.application.monolith.warehouses.domain.ports;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import java.util.List;

public interface WarehouseStore {

  List<Warehouse> getAll();

  void create(Warehouse warehouse);

  void update(Warehouse warehouse);

  void remove(Warehouse warehouse);

  /**
   * Looks up an active record by its technical identifier.
   *
   * @param id database identifier
   * @return active warehouse data, or null when absent or archived
   */
  Warehouse findWarehouseById(Long id);

  Warehouse findByBusinessUnitCode(String buCode);

  /**
   * Counts active records at a location.
   *
   * @param location exact location identifier
   * @param excludedCode replacement business code to exclude, or null to include all codes
   * @return number of matching active warehouses
   */
  long countActiveByLocation(String location, String excludedCode);

  /**
   * Sums the capacity of active records at a location.
   *
   * @param location exact location identifier
   * @param excludedCode replacement business code to exclude, or null to include all codes
   * @return total matching capacity, or zero when no active records match
   */
  long sumActiveCapacityByLocation(String location, String excludedCode);
}
