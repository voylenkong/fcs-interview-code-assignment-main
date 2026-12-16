package com.fulfilment.application.monolith.stores;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

public class StoreLegacyTest {

  @ParameterizedTest
  @CsvSource(
      value = {"42, Store A, 7", "1, Empty stock, 0", "NULL, NULL, 0"},
      nullValues = "NULL")
  public void preservesSnapshotComponents(
          Long id,
          String name,
          int quantity
  ) {
    var snapshot = new StoreLegacy(
            id,
            name,
            quantity
    );

    assertEquals(id, snapshot.id());
    assertEquals(name, snapshot.name());
    assertEquals(quantity, snapshot.quantityProductsInStock());
  }
}
