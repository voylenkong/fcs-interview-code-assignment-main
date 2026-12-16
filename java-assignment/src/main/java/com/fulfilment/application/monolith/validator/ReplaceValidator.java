package com.fulfilment.application.monolith.validator;

/**
 * Validates a model before replacement.
 *
 * @param <T> model type handled by the validator
 */
public interface ReplaceValidator<T> {

  /**
   * Checks replacement rules using the version already found by the operation.
   *
   * @param model proposed replacement
   * @param current active version already found by the use case
   * @throws jakarta.ws.rs.BadRequestException if validation errors were collected
   */
  void validateReplaceModel(T model, T current);
}
