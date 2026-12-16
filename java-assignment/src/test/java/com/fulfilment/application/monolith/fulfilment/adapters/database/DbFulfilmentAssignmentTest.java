package com.fulfilment.application.monolith.fulfilment.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fulfilment.application.monolith.products.Product;
import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import org.junit.jupiter.api.Test;

/** Tests entity-to-domain mapping without a database or repository. */
class DbFulfilmentAssignmentTest {

  /** Copies all four identifiers and keeps the mapped model independent of entity changes. */
  @Test
  void mapsAssignmentAndReferenceIds() {
    var entity = new DbFulfilmentAssignment();
    entity.id = 41L;
    entity.store = new Store();
    entity.store.id = 12L;
    entity.product = new Product();
    entity.product.id = 23L;
    entity.warehouse = new DbWarehouse();
    entity.warehouse.id = 34L;

    var assignment = entity.toFulfilmentAssignment();
    entity.id = 99L;
    entity.store.id = 99L;
    entity.product.id = 99L;
    entity.warehouse.id = 99L;

    assertEquals(41L, assignment.id);
    assertEquals(12L, assignment.storeId);
    assertEquals(23L, assignment.productId);
    assertEquals(34L, assignment.warehouseId);
  }
}
