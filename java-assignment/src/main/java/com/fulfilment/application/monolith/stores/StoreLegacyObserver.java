package com.fulfilment.application.monolith.stores;

import com.fulfilment.application.monolith.mapper.StoreMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

/** Forwards committed store events to the existing legacy gateway. */
@ApplicationScoped
public class StoreLegacyObserver {

  private static final Logger LOGGER = Logger.getLogger(StoreLegacyObserver.class);

  @Inject LegacyStoreManagerGateway legacyStoreManagerGateway;
  @Inject StoreMapper mapper;

  /**
   * Sends a creation snapshot after the publishing transaction commits successfully. Gateway
   * failures are logged without propagating them to the completed transaction.
   *
   * @param event creation event containing the captured store state
   */
  void onStoreCreated(@Observes(during = TransactionPhase.AFTER_SUCCESS) StoreCreatedEvent event) {
    try {
      legacyStoreManagerGateway.createStoreOnLegacySystem(mapper.toStore(event.store()));
    } catch (RuntimeException exception) {
      LOGGER.errorf(
              exception,
              "Failed to sync committed Store creation %s to the legacy system",
              event.store().id()
      );
    }
  }

  /**
   * Sends an update snapshot after the publishing transaction commits successfully. Gateway
   * failures are logged without propagating them to the completed transaction.
   *
   * @param event update event containing the captured store state
   */
  void onStoreUpdated(@Observes(during = TransactionPhase.AFTER_SUCCESS) StoreUpdatedEvent event) {
    try {
      legacyStoreManagerGateway.updateStoreOnLegacySystem(mapper.toStore(event.store()));
    } catch (RuntimeException exception) {
      LOGGER.errorf(
              exception,
              "Failed to sync committed Store update %s to the legacy system",
              event.store().id()
      );
    }
  }
}
