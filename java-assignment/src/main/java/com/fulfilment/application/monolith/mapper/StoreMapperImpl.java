package com.fulfilment.application.monolith.mapper;

import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.stores.StoreCreatedEvent;
import com.fulfilment.application.monolith.stores.StoreLegacy;
import com.fulfilment.application.monolith.stores.StoreUpdatedEvent;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class StoreMapperImpl implements StoreMapper {

  @Override
  public StoreCreatedEvent toStoreCreatedEvent(Store store) {
    return new StoreCreatedEvent(toStoreLegacy(store));
  }

  @Override
  public StoreUpdatedEvent toStoreUpdatedEvent(Store store) {
    return new StoreUpdatedEvent(toStoreLegacy(store));
  }

  @Override
  public StoreLegacy toStoreLegacy(Store store) {
    return new StoreLegacy(
            store.id,
            store.name,
            store.quantityProductsInStock
    );
  }

  @Override
  public Store toStore(StoreLegacy store) {
    var entity = new Store(store.name());
    entity.id = store.id();
    entity.quantityProductsInStock = store.quantityProductsInStock();
    return entity;
  }
}
