package com.fulfilment.application.monolith.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.FulfilmentAssignmentStore;
import jakarta.ws.rs.BadRequestException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** Tests BONUS limit decisions without executing repository queries or the assignment operation. */
class FulfilmentAssignmentCreateValidatorTest {

  private final FulfilmentAssignmentStore store = mock(FulfilmentAssignmentStore.class);
  private final FulfilmentAssignmentCreateValidator validator =
      new FulfilmentAssignmentCreateValidator(store);

  /** Accepts the final allowed counts and does not count existing memberships again. */
  @ParameterizedTest
  @EnumSource(Membership.class)
  void acceptsBoundaryWithExistingMemberships(Membership membership) {
    var assignment = assignment();
    boolean sameAssignment = membership == Membership.ALL;
    boolean sameStoreWarehouse = sameAssignment || membership == Membership.STORE_WAREHOUSE;
    boolean sameProductWarehouse = sameAssignment || membership == Membership.PRODUCT_WAREHOUSE;
    when(store.existsByStoreAndProductAndWarehouse(
            assignment.storeId,
            assignment.productId,
            assignment.warehouseId
    )).thenReturn(sameAssignment);
    when(store.existsByStoreAndWarehouse(assignment.storeId, assignment.warehouseId))
        .thenReturn(sameStoreWarehouse);
    when(store.existsByProductAndWarehouse(assignment.productId, assignment.warehouseId))
        .thenReturn(sameProductWarehouse);
    when(store.countWarehousesByStoreAndProduct(assignment.storeId, assignment.productId))
        .thenReturn(sameAssignment ? 2L : 1L);
    when(store.countWarehousesByStore(assignment.storeId))
        .thenReturn(sameStoreWarehouse ? 3L : 2L);
    when(store.countProductsByWarehouse(assignment.warehouseId))
        .thenReturn(sameProductWarehouse ? 5L : 4L);

    assertDoesNotThrow(() -> validator.validateCreateModel(assignment));

    verify(store).existsByStoreAndProductAndWarehouse(
            assignment.storeId,
            assignment.productId,
            assignment.warehouseId
    );
    verify(store).existsByStoreAndWarehouse(assignment.storeId, assignment.warehouseId);
    verify(store).existsByProductAndWarehouse(assignment.productId, assignment.warehouseId);
  }

  /** Rejects each exhausted limit while the other two limits still allow the assignment. */
  @ParameterizedTest
  @CsvSource({
    "2,0,0,at most 2 warehouses per store",
    "0,3,0,at most 3 warehouses",
    "0,0,5,at most 5 product types"
  })
  void rejectsNewMembershipBeyondLimit(
          long warehousesForProduct,
          long warehousesForStore,
          long productsForWarehouse,
          String expectedMessage
  ) {
    var assignment = assignment();
    when(store.countWarehousesByStoreAndProduct(assignment.storeId, assignment.productId))
        .thenReturn(warehousesForProduct);
    when(store.countWarehousesByStore(assignment.storeId)).thenReturn(warehousesForStore);
    when(store.countProductsByWarehouse(assignment.warehouseId)).thenReturn(productsForWarehouse);

    var failure = assertThrows(
            BadRequestException.class,
            () -> validator.validateCreateModel(assignment)
    );

    assertTrue(failure.getMessage().contains(expectedMessage));
  }

  /** Creates an input model without calling another application component. */
  private FulfilmentAssignment assignment() {
    var assignment = new FulfilmentAssignment();
    assignment.storeId = 12L;
    assignment.productId = 23L;
    assignment.warehouseId = 34L;
    return assignment;
  }

  private enum Membership {
    NONE,
    STORE_WAREHOUSE,
    PRODUCT_WAREHOUSE,
    ALL
  }
}
