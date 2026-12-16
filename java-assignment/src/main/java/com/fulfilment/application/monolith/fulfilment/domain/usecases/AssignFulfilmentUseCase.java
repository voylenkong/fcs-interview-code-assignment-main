package com.fulfilment.application.monolith.fulfilment.domain.usecases;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.AssignFulfilmentOperation;
import com.fulfilment.application.monolith.fulfilment.domain.ports.FulfilmentAssignmentStore;
import com.fulfilment.application.monolith.validator.CreateValidator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

/** Validates and stores a fulfilment assignment in one transaction. */
@ApplicationScoped
public class AssignFulfilmentUseCase implements AssignFulfilmentOperation {

  private final FulfilmentAssignmentStore store;
  private final CreateValidator<FulfilmentAssignment> validator;

  /** Supplies the assignment storage port and its creation validator. */
  public AssignFulfilmentUseCase(
      FulfilmentAssignmentStore store, CreateValidator<FulfilmentAssignment> validator) {
    this.store = store;
    this.validator = validator;
  }

  @Override
  @Transactional
  public void assign(FulfilmentAssignment assignment) {
    validator.validateCreateModel(assignment);
    store.create(assignment);
  }
}
