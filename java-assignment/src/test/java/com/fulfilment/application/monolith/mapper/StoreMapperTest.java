package com.fulfilment.application.monolith.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.stores.StoreCreatedEvent;
import com.fulfilment.application.monolith.stores.StoreLegacy;
import com.fulfilment.application.monolith.stores.StoreUpdatedEvent;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

public class StoreMapperTest {

  private final StoreMapper mapper = new StoreMapperImpl();

  @ParameterizedTest
  @MethodSource("storeData")
  public void mapsAnIndependentLegacySnapshot(StoreLegacy expected) {
    var store = newStore(expected);
    var snapshot = mapper.toStoreLegacy(store);

    store.id = 99L;
    store.name = "Changed";
    store.quantityProductsInStock = 99;

    assertEquals(expected, snapshot);
  }

  @ParameterizedTest
  @MethodSource("storeData")
  public void mapsCreatedEvent(StoreLegacy expected) {
    var event = mapper.toStoreCreatedEvent(newStore(expected));

    assertEquals(new StoreCreatedEvent(expected), event);
  }

  @ParameterizedTest
  @MethodSource("storeData")
  public void mapsUpdatedEvent(StoreLegacy expected) {
    var event = mapper.toStoreUpdatedEvent(newStore(expected));

    assertEquals(new StoreUpdatedEvent(expected), event);
  }

  @ParameterizedTest
  @MethodSource("storeData")
  public void mapsLegacySnapshotToStore(StoreLegacy expected) {
    var store = mapper.toStore(expected);

    assertEquals(expected.id(), store.id);
    assertEquals(expected.name(), store.name);
    assertEquals(expected.quantityProductsInStock(), store.quantityProductsInStock);
  }

  private static Stream<StoreLegacy> storeData() {
    return Stream.of(
            new StoreLegacy(
                    42L,
                    "Store A",
                    7
            ),
            new StoreLegacy(
                    1L,
                    "Empty stock",
                    0
            ),
            new StoreLegacy(
                    null,
                    null,
                    0
            )
    );
  }

  private Store newStore(StoreLegacy source) {
    var store = new Store(source.name());
    store.id = source.id();
    store.quantityProductsInStock = source.quantityProductsInStock();
    return store;
  }
}
