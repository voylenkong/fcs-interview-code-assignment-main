package com.fulfilment.application.monolith.mapper;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;

/** Converts warehouse REST payloads and domain models. */
public interface WarehouseMapper {

  /**
   * Copies client business fields, ignoring the client identifier.
   *
   * @param request client payload, or null when no body was supplied
   * @return new domain data without server-managed fields, or null for a null request
   */
  Warehouse toWarehouse(com.warehouse.api.beans.Warehouse request);

  /**
   * Copies domain fields into a response, including a nullable technical identifier.
   *
   * @param warehouse source domain data, or null
   * @return API representation, or null for a null source
   */
  com.warehouse.api.beans.Warehouse toWarehouseRs(Warehouse warehouse);
}
