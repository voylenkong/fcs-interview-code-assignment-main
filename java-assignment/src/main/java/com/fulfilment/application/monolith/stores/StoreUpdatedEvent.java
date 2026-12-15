package com.fulfilment.application.monolith.stores;

/**
 * Update notification published within the store transaction for after-commit processing.
 *
 * @param store immutable snapshot of the updated store
 */
public record StoreUpdatedEvent(StoreLegacy store) {}
