package com.fulfilment.application.monolith.stores;

/**
 * Immutable store state carried across the transaction boundary.
 *
 * @param id database identifier, or null before persistence
 * @param name store name copied from the entity
 * @param quantityProductsInStock number of items copied from the entity
 */
public record StoreLegacy(
        Long id,
        String name,
        int quantityProductsInStock
) {}
