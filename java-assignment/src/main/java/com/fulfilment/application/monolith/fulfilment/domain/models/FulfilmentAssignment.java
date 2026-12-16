package com.fulfilment.application.monolith.fulfilment.domain.models;

/** Identifies the warehouse supplying a product to a store without depending on persistence. */
public class FulfilmentAssignment {

  /** Technical identifier assigned when the assignment is stored. */
  public Long id;

  public Long storeId;

  public Long productId;

  public Long warehouseId;
}
