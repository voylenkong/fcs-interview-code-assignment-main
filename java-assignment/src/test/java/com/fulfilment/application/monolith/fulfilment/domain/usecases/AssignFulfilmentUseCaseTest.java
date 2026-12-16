package com.fulfilment.application.monolith.fulfilment.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.FulfilmentAssignmentStore;
import com.fulfilment.application.monolith.validator.CreateValidator;
import jakarta.ws.rs.BadRequestException;
import org.junit.jupiter.api.Test;

/** Tests assignment orchestration with both validation and persistence replaced by mocks. */
class AssignFulfilmentUseCaseTest {

  private final FulfilmentAssignmentStore store = mock(FulfilmentAssignmentStore.class);

  @SuppressWarnings("unchecked")
  private final CreateValidator<FulfilmentAssignment> validator = mock(CreateValidator.class);

  private final AssignFulfilmentUseCase useCase = new AssignFulfilmentUseCase(store, validator);

  /** Validates before saving the same model and preserves the identifier returned by storage. */
  @Test
  void validatesBeforeSavingAssignment() {
    var assignment = new FulfilmentAssignment();
    doAnswer(invocation -> {
      assignment.id = 41L;
      return null;
    }).when(store).create(assignment);

    useCase.assign(assignment);

    var order = inOrder(validator, store);
    order.verify(validator).validateCreateModel(assignment);
    order.verify(store).create(assignment);
    order.verifyNoMoreInteractions();
    assertEquals(41L, assignment.id);
  }

  /** Leaves storage untouched when the validator rejects the assignment. */
  @Test
  void validationFailurePreventsSaving() {
    var assignment = new FulfilmentAssignment();
    var failure = new BadRequestException("BONUS limit exceeded");
    doThrow(failure).when(validator).validateCreateModel(assignment);

    assertSame(failure, assertThrows(BadRequestException.class, () -> useCase.assign(assignment)));

    verifyNoInteractions(store);
  }
}
