package com.fulfilment.application.monolith.stores;

import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

public class StoreEventsTest {

  @ParameterizedTest
  @CsvSource({"42, Store A, 7", "1, Empty stock, 0"})
  public void createdEventCarriesTheSuppliedSnapshot(
          Long id,
          String name,
          int quantity
  ) {
    var snapshot = new StoreLegacy(
            id,
            name,
            quantity
    );

    var event = new StoreCreatedEvent(snapshot);

    assertSame(snapshot, event.store());
  }

  @ParameterizedTest
  @CsvSource({"42, Store A, 7", "1, Empty stock, 0"})
  public void updatedEventCarriesTheSuppliedSnapshot(
          Long id,
          String name,
          int quantity
  ) {
    var snapshot = new StoreLegacy(
            id,
            name,
            quantity
    );

    var event = new StoreUpdatedEvent(snapshot);

    assertSame(snapshot, event.store());
  }
}
