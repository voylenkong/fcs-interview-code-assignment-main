package com.fulfilment.application.monolith.validator;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.FulfilmentAssignmentStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.BadRequestException;
import java.util.ArrayList;

/** Checks the three BONUS limits, counting only new warehouses or products. */
@ApplicationScoped
public class FulfilmentAssignmentCreateValidator implements CreateValidator<FulfilmentAssignment> {

  private static final int MAX_WAREHOUSES_PER_PRODUCT_PER_STORE = 2;
  private static final int MAX_WAREHOUSES_PER_STORE = 3;
  private static final int MAX_PRODUCTS_PER_WAREHOUSE = 5;

  private final FulfilmentAssignmentStore store;

  /** Supplies the assignment lookup and distinct-count operations. */
  public FulfilmentAssignmentCreateValidator(FulfilmentAssignmentStore store) {
    this.store = store;
  }

  @Override
  public void validateCreateModel(FulfilmentAssignment assignment) {
    var errors = new ArrayList<String>();
    if (!store.existsByStoreAndProductAndWarehouse(
            assignment.storeId,
            assignment.productId,
            assignment.warehouseId
        )
        && store.countWarehousesByStoreAndProduct(assignment.storeId, assignment.productId)
            >= MAX_WAREHOUSES_PER_PRODUCT_PER_STORE) {
      errors.add("A product can be fulfilled by at most 2 warehouses per store.");
    }
    if (!store.existsByStoreAndWarehouse(assignment.storeId, assignment.warehouseId)
        && store.countWarehousesByStore(assignment.storeId) >= MAX_WAREHOUSES_PER_STORE) {
      errors.add("A store can be fulfilled by at most 3 warehouses.");
    }
    if (!store.existsByProductAndWarehouse(assignment.productId, assignment.warehouseId)
        && store.countProductsByWarehouse(assignment.warehouseId) >= MAX_PRODUCTS_PER_WAREHOUSE) {
      errors.add("A warehouse can supply at most 5 product types.");
    }
    if (!errors.isEmpty()) {
      throw new BadRequestException("Validation errors: " + errors);
    }
  }
}
