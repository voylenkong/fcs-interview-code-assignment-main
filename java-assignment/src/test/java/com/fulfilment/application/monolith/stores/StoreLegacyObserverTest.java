package com.fulfilment.application.monolith.stores;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.mapper.StoreMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

public class StoreLegacyObserverTest {

  private StoreLegacyObserver observer;
  private StoreMapper mapper;
  private LegacyStoreManagerGateway gateway;

  @BeforeEach
  public void setUp() {
    mapper = mock(StoreMapper.class);
    gateway = mock(LegacyStoreManagerGateway.class);
    observer = new StoreLegacyObserver();
    observer.mapper = mapper;
    observer.legacyStoreManagerGateway = gateway;
  }

  @ParameterizedTest
  @EnumSource(EventType.class)
  public void forwardsSnapshotToTheMatchingGatewayMethod(EventType eventType) {
    var snapshot = new StoreLegacy(
            42L,
            "Store A",
            7
    );
    var mapped = new Store("Mapped store");
    when(mapper.toStore(same(snapshot))).thenReturn(mapped);

    dispatch(eventType, snapshot);

    verify(mapper).toStore(same(snapshot));
    switch (eventType) {
      case CREATED -> verify(gateway).createStoreOnLegacySystem(same(mapped));
      case UPDATED -> verify(gateway).updateStoreOnLegacySystem(same(mapped));
    }
    verifyNoMoreInteractions(mapper, gateway);
  }

  @ParameterizedTest
  @EnumSource(EventType.class)
  public void doesNotPropagateGatewayFailure(EventType eventType) {
    var snapshot = new StoreLegacy(
            42L,
            "Store A",
            7
    );
    var mapped = new Store("Mapped store");
    when(mapper.toStore(same(snapshot))).thenReturn(mapped);
    var failure = new IllegalStateException("Legacy system unavailable");
    switch (eventType) {
      case CREATED -> doThrow(failure).when(gateway).createStoreOnLegacySystem(same(mapped));
      case UPDATED -> doThrow(failure).when(gateway).updateStoreOnLegacySystem(same(mapped));
    }

    assertDoesNotThrow(() -> dispatch(eventType, snapshot));

    verify(mapper).toStore(same(snapshot));
    switch (eventType) {
      case CREATED -> verify(gateway).createStoreOnLegacySystem(same(mapped));
      case UPDATED -> verify(gateway).updateStoreOnLegacySystem(same(mapped));
    }
    verifyNoMoreInteractions(mapper, gateway);
  }

  @ParameterizedTest
  @EnumSource(EventType.class)
  public void doesNotCallGatewayWhenMappingFails(EventType eventType) {
    var snapshot = new StoreLegacy(
            42L,
            "Store A",
            7
    );
    when(mapper.toStore(same(snapshot))).thenThrow(new IllegalStateException("Mapping failed"));

    assertDoesNotThrow(() -> dispatch(eventType, snapshot));

    verify(mapper).toStore(same(snapshot));
    verifyNoMoreInteractions(mapper);
    verifyNoInteractions(gateway);
  }

  private void dispatch(EventType eventType, StoreLegacy store) {
    switch (eventType) {
      case CREATED -> observer.onStoreCreated(new StoreCreatedEvent(store));
      case UPDATED -> observer.onStoreUpdated(new StoreUpdatedEvent(store));
    }
  }

  enum EventType {
    CREATED,
    UPDATED
  }
}
