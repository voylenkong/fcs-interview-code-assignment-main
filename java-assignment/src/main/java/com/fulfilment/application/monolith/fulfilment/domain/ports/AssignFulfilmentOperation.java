package com.fulfilment.application.monolith.fulfilment.domain.ports;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;

/** Assigns a warehouse to supply a product to a store within the three BONUS limits. */
public interface AssignFulfilmentOperation {

  /**
   * Validates and saves an assignment, returning its identifier in the supplied model.
   *
   * @param assignment assignment containing the store, product and warehouse identifiers
   * @throws jakarta.ws.rs.BadRequestException if the assignment would exceed a BONUS limit
   */
  void assign(FulfilmentAssignment assignment);
}
