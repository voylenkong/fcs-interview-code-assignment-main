package com.fulfilment.application.monolith.validator;

/**
 * Validates a model before creation.
 *
 * @param <T> model type handled by the validator
 */
public interface CreateValidator<T> {

  /**
   * Checks creation rules and reports accumulated violations.
   *
   * @param model proposed new model, or null when no request body was supplied
   * @throws jakarta.ws.rs.BadRequestException if validation errors were collected
   */
  void validateCreateModel(T model);
}
