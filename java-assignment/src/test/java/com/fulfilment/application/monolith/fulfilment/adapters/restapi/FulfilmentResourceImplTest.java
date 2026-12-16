package com.fulfilment.application.monolith.fulfilment.adapters.restapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.AssignFulfilmentOperation;
import com.fulfilment.api.beans.AssignFulfilmentRequest;
import jakarta.ws.rs.BadRequestException;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

/** Tests request mapping and delegation without running HTTP, validation, or persistence. */
class FulfilmentResourceImplTest {

  private final AssignFulfilmentOperation operation = mock(AssignFulfilmentOperation.class);
  private final FulfilmentResourceImpl resource = new FulfilmentResourceImpl(operation);

  /** Maps the generated request to the operation and maps its result to the generated response. */
  @Test
  void mapsRequestAndReturnsSavedAssignment() {
    var request = request(
            12L,
            23L,
            34L
    );
    doAnswer(invocation -> {
      invocation.getArgument(0, FulfilmentAssignment.class).id = 41L;
      return null;
    }).when(operation).assign(any(FulfilmentAssignment.class));

    var response = resource.assignFulfilment(request);

    var assignment = ArgumentCaptor.forClass(FulfilmentAssignment.class);
    verify(operation).assign(assignment.capture());
    verifyNoMoreInteractions(operation);
    assertEquals(12L, assignment.getValue().storeId);
    assertEquals(23L, assignment.getValue().productId);
    assertEquals(34L, assignment.getValue().warehouseId);
    assertEquals(41L, response.getId());
    assertEquals(12L, response.getStoreId());
    assertEquals(23L, response.getProductId());
    assertEquals(34L, response.getWarehouseId());
  }

  /** Rejects an incomplete request before invoking the application operation. */
  @ParameterizedTest
  @MethodSource("incompleteRequests")
  void rejectsMissingIdentifiers(AssignFulfilmentRequest request) {
    var failure = assertThrows(BadRequestException.class, () -> resource.assignFulfilment(request));

    assertEquals(400, failure.getResponse().getStatus());
    verifyNoInteractions(operation);
  }

  /** Supplies a missing body and each missing identifier as separate test cases. */
  static Stream<AssignFulfilmentRequest> incompleteRequests() {
    return Stream.of(
            null,
            request(
                    null,
                    23L,
                    34L
            ),
            request(
                    12L,
                    null,
                    34L
            ),
            request(
                    12L,
                    23L,
                    null
            )
    );
  }

  /** Creates a generated request DTO without invoking the resource or application operation. */
  private static AssignFulfilmentRequest request(
          Long storeId,
          Long productId,
          Long warehouseId
  ) {
    var request = new AssignFulfilmentRequest();
    request.setStoreId(storeId);
    request.setProductId(productId);
    request.setWarehouseId(warehouseId);
    return request;
  }
}
