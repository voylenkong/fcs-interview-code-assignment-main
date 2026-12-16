package com.fulfilment.application.monolith.fulfilment.domain.ports;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;

/** Provides assignment storage and BONUS counts without exposing database entities. */
public interface FulfilmentAssignmentStore {

  /**
   * Saves an assignment and copies its generated identifier into the supplied model.
   *
   * @param assignment assignment referring to an existing store, product and warehouse
   */
  void create(FulfilmentAssignment assignment);

  /**
   * Reads an assignment by its technical identifier.
   *
   * @param id assignment identifier
   * @return stored assignment, or null when no assignment matches
   */
  FulfilmentAssignment findAssignmentById(Long id);

  /**
   * Counts different warehouses supplying a particular product to a store.
   *
   * @param storeId store receiving the product
   * @param productId product being supplied
   * @return number of distinct warehouses, or zero when no assignments match
   */
  long countWarehousesByStoreAndProduct(Long storeId, Long productId);

  /**
   * Counts different warehouses supplying a store across all its products.
   *
   * @param storeId store receiving the products
   * @return number of distinct warehouses, or zero when no assignments match
   */
  long countWarehousesByStore(Long storeId);

  /**
   * Counts different products supplied by a warehouse across all its stores.
   *
   * @param warehouseId warehouse supplying the products
   * @return number of distinct products, or zero when no assignments match
   */
  long countProductsByWarehouse(Long warehouseId);

  /**
   * Checks whether a warehouse already supplies a particular product to a store.
   *
   * @param storeId store receiving the product
   * @param productId product being supplied
   * @param warehouseId warehouse supplying the product
   * @return true when the assignment already exists
   */
  boolean existsByStoreAndProductAndWarehouse(
          Long storeId,
          Long productId,
          Long warehouseId
  );

  /**
   * Checks whether a warehouse already supplies any product to a store.
   *
   * @param storeId store receiving products
   * @param warehouseId warehouse supplying products
   * @return true when at least one matching assignment exists
   */
  boolean existsByStoreAndWarehouse(Long storeId, Long warehouseId);

  /**
   * Checks whether a warehouse already supplies a product to any store.
   *
   * @param productId product being supplied
   * @param warehouseId warehouse supplying the product
   * @return true when at least one matching assignment exists
   */
  boolean existsByProductAndWarehouse(Long productId, Long warehouseId);
}
