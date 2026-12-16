package com.fulfilment.application.monolith.stores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.mapper.StoreMapper;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.enterprise.event.Event;
import jakarta.ws.rs.WebApplicationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

public class StoreResourceUnitTest {

  private StoreResource resource;
  private StoreMapper mapper;
  private Event<StoreCreatedEvent> createdEvents;
  private Event<StoreUpdatedEvent> updatedEvents;

  @BeforeEach
  @SuppressWarnings("unchecked")
  public void setUp() {
    mapper = mock(StoreMapper.class);
    createdEvents = mock(Event.class);
    updatedEvents = mock(Event.class);
    resource = new StoreResource();
    resource.mapper = mapper;
    resource.storeCreatedEvent = createdEvents;
    resource.storeUpdatedEvent = updatedEvents;
  }

  @Test
  public void publishesCreatedEventAfterPersistingTheStore() {
    var store = mock(Store.class);
    doAnswer(
            invocation -> {
              store.id = 42L;
              return null;
            })
        .when(store)
        .persist();
    var event = new StoreCreatedEvent(new StoreLegacy(
            42L,
            "Created",
            7
    ));
    when(mapper.toStoreCreatedEvent(same(store))).thenReturn(event);

    var response = resource.create(store);

    assertEquals(201, response.getStatus());
    assertSame(store, response.getEntity());
    var order = inOrder(
            store,
            mapper,
            createdEvents
    );
    order.verify(store).persist();
    order.verify(mapper).toStoreCreatedEvent(same(store));
    order.verify(createdEvents).fire(same(event));
    order.verifyNoMoreInteractions();
    verifyNoInteractions(updatedEvents);
  }

  @ParameterizedTest
  @EnumSource(UpdateOperation.class)
  public void publishesUpdatedEventFromTheSavedEntity(UpdateOperation operation) {
    var existing = new Store("Existing");
    existing.id = 42L;
    existing.quantityProductsInStock = 5;
    var request = new Store("Requested");
    request.quantityProductsInStock = 0;
    var event = new StoreUpdatedEvent(new StoreLegacy(
            42L,
            "Requested",
            0
    ));
    when(mapper.toStoreUpdatedEvent(same(existing)))
        .thenAnswer(
            invocation -> {
              assertEquals("Requested", existing.name);
              assertEquals(0, existing.quantityProductsInStock);
              return event;
            });

    try (var lookup = mockStatic(PanacheEntityBase.class)) {
      lookup.when(() -> Store.findById(42L)).thenReturn(existing);

      var result =
          switch (operation) {
            case PUT -> resource.update(42L, request);
            case PATCH -> resource.patch(42L, request);
          };

      assertSame(existing, result);
      lookup.verify(() -> Store.findById(42L));
      lookup.verifyNoMoreInteractions();
    }
    var order = inOrder(mapper, updatedEvents);
    order.verify(mapper).toStoreUpdatedEvent(same(existing));
    order.verify(updatedEvents).fire(same(event));
    order.verifyNoMoreInteractions();
    verifyNoInteractions(createdEvents);
  }

  @Test
  public void doesNotPublishWhenPersistenceFails() {
    var store = mock(Store.class);
    var failure = new IllegalStateException("Persistence failed");
    doThrow(failure).when(store).persist();

    assertSame(failure, assertThrows(IllegalStateException.class, () -> resource.create(store)));

    verifyNoInteractions(
            mapper,
            createdEvents,
            updatedEvents
    );
  }

  /** Rejects a client-supplied ID without persisting or publishing an event. */
  @Test
  void rejectsCreationWithId() {
    var store = mock(Store.class);
    store.id = 42L;

    var failure = assertThrows(WebApplicationException.class, () -> resource.create(store));

    assertEquals(422, failure.getResponse().getStatus());
    verifyNoInteractions(
            store,
            mapper,
            createdEvents,
            updatedEvents
    );
  }

  /** Rejects a missing name before looking up an existing store or publishing an event. */
  @ParameterizedTest
  @EnumSource(UpdateOperation.class)
  void rejectsUpdateWithoutName(UpdateOperation operation) {
    var request = new Store();

    try (var lookup = mockStatic(PanacheEntityBase.class)) {
      var failure = assertThrows(WebApplicationException.class, () -> {
        switch (operation) {
          case PUT -> resource.update(42L, request);
          case PATCH -> resource.patch(42L, request);
        }
      });

      assertEquals(422, failure.getResponse().getStatus());
      lookup.verifyNoInteractions();
    }
    verifyNoInteractions(
            mapper,
            createdEvents,
            updatedEvents
    );
  }

  /** Reports a missing store without mapping or publishing an update. */
  @ParameterizedTest
  @EnumSource(UpdateOperation.class)
  void rejectsUpdateOfMissingStore(UpdateOperation operation) {
    var request = new Store("Requested");

    try (var lookup = mockStatic(PanacheEntityBase.class)) {
      lookup.when(() -> Store.findById(42L)).thenReturn(null);

      var failure = assertThrows(WebApplicationException.class, () -> {
        switch (operation) {
          case PUT -> resource.update(42L, request);
          case PATCH -> resource.patch(42L, request);
        }
      });

      assertEquals(404, failure.getResponse().getStatus());
      lookup.verify(() -> Store.findById(42L));
      lookup.verifyNoMoreInteractions();
    }
    verifyNoInteractions(
            mapper,
            createdEvents,
            updatedEvents
    );
  }

  enum UpdateOperation {
    PUT,
    PATCH
  }
}
