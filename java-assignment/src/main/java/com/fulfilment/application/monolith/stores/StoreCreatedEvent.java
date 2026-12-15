package com.fulfilment.application.monolith.stores;

/**
 * Creation notification published within the store transaction for after-commit processing.
 *
 * @param store immutable snapshot of the newly persisted store
 */
public record StoreCreatedEvent(StoreLegacy store) {}
