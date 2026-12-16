package com.fulfilment.application.monolith.validator;

/**
 * Validates a model before archival.
 *
 * @param <T> model type handled by the validator
 */
public interface ArchiveValidator<T> {

  /**
   * Checks the request data needed to archive an active model.
   *
   * @param model model identifying the business identity to archive
   * @throws jakarta.ws.rs.BadRequestException if validation errors were collected
   */
  void validateArchiveModel(T model);
}
