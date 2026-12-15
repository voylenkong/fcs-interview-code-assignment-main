package com.fulfilment.application.monolith.mapper;

import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.stores.StoreCreatedEvent;
import com.fulfilment.application.monolith.stores.StoreLegacy;
import com.fulfilment.application.monolith.stores.StoreUpdatedEvent;

/** Maps Store entities to immutable legacy snapshots and transactional event payloads. */
public interface StoreMapper {

  /**
   * Captures the current store fields in a creation event.
   *
   * @param store non-null store whose state is being published
   * @return a creation event containing an independent immutable snapshot
   */
  StoreCreatedEvent toStoreCreatedEvent(Store store);

  /**
   * Captures the current store fields in an update event.
   *
   * @param store non-null store whose state is being published
   * @return an update event containing an independent immutable snapshot
   */
  StoreUpdatedEvent toStoreUpdatedEvent(Store store);

  /**
   * Copies the store fields without retaining a reference to the entity.
   *
   * @param store non-null source entity
   * @return an immutable snapshot preserving the identifier, name and stock
   */
  StoreLegacy toStoreLegacy(Store store);

  /**
   * Creates a Store object for the existing legacy gateway without persisting it.
   *
   * @param store non-null legacy snapshot
   * @return a new, unmanaged Store containing the snapshot fields
   */
  Store toStore(StoreLegacy store);
}
