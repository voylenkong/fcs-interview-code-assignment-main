package com.fulfilment.application.monolith.stores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Inject;
import jakarta.transaction.RollbackException;
import jakarta.transaction.Status;
import jakarta.transaction.UserTransaction;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Integration tests of Store Must have using CDI and PostgreSQL transactions. */
@QuarkusTest
public class StoreResourceTest {

  @Inject StoreResource resource;
  @Inject UserTransaction transaction;
  @Inject RecordingGateway gateway;

  private final List<Long> storeIds = new ArrayList<>();

  @AfterEach
  public void cleanUp() throws Exception {
    if (transaction.getStatus() != Status.STATUS_NO_TRANSACTION) {
      transaction.rollback();
    }
    QuarkusTransaction.requiringNew().run(() -> storeIds.forEach(id -> Store.deleteById(id)));
    gateway.calls().clear();
  }

  @ParameterizedTest
  @EnumSource(Operation.class)
  public void sendsCommittedStateOnlyAfterCommit(Operation operation) throws Exception {
    var existing = operation == Operation.CREATE ? null : persistStore();
    var request = newStore(0);

    transaction.begin();
    var result = apply(
            operation,
            existing,
            request
    );
    Store.flush();
    assertTrue(gateway.calls().isEmpty(), "Legacy must not be called even after flush");
    transaction.commit();

    var expected = new StoreLegacy(
            result.id,
            request.name,
            0
    );
    var gatewayOperation = operation == Operation.PATCH ? Operation.UPDATE : operation;
    assertEquals(List.of(new Call(
            gatewayOperation,
            expected,
            expected
    )), gateway.calls());
  }

  @ParameterizedTest
  @EnumSource(Operation.class)
  public void doesNotSendRolledBackChanges(Operation operation) throws Exception {
    var existing = operation == Operation.CREATE ? null : persistStore();
    var original = existing == null ? null : snapshot(existing);

    transaction.begin();
    var result = apply(
            operation,
            existing,
            newStore(0)
    );
    Store.flush();
    assertTrue(gateway.calls().isEmpty());
    transaction.rollback();

    assertTrue(gateway.calls().isEmpty(), "Rollback must not notify legacy");
    var stored =
        QuarkusTransaction.requiringNew()
            .call(
                () -> {
                  Store entity = Store.findById(result.id);
                  return entity == null ? null : snapshot(entity);
                });
    assertEquals(original, stored);
  }

  @ParameterizedTest
  @EnumSource(Operation.class)
  public void doesNotSendWhenCommitFails(Operation operation) throws Exception {
    var existing = operation == Operation.CREATE ? null : persistStore();
    var original = existing == null ? null : snapshot(existing);
    var duplicate = new Store("TONSTAD");

    transaction.begin();
    var result = apply(
            operation,
            existing,
            duplicate
    );
    assertTrue(gateway.calls().isEmpty());
    assertThrows(RollbackException.class, () -> transaction.commit());

    assertTrue(gateway.calls().isEmpty(), "A failed commit must not notify legacy");
    var stored =
        QuarkusTransaction.requiringNew()
            .call(
                () -> {
                  Store entity = Store.findById(result.id);
                  return entity == null ? null : snapshot(entity);
                });
    assertEquals(original, stored);
  }

  private Store apply(
          Operation operation,
          Store existing,
          Store request
  ) {
    return switch (operation) {
      case CREATE -> {
        var created = (Store) resource.create(request).getEntity();
        storeIds.add(created.id);
        yield created;
      }
      case UPDATE -> resource.update(existing.id, request);
      case PATCH -> resource.patch(existing.id, request);
    };
  }

  private Store persistStore() {
    var store = newStore(5);
    QuarkusTransaction.requiringNew().run(store::persist);
    storeIds.add(store.id);
    return store;
  }

  private Store newStore(int quantity) {
    var store = new Store(UUID.randomUUID().toString());
    store.quantityProductsInStock = quantity;
    return store;
  }

  enum Operation {
    CREATE,
    UPDATE,
    PATCH
  }

  private static StoreLegacy snapshot(Store store) {
    return new StoreLegacy(
            store.id,
            store.name,
            store.quantityProductsInStock
    );
  }

  /**
   * Captures a gateway invocation and the state independently visible in the database.
   *
   * @param operation gateway method that was called
   * @param sent state passed to the gateway
   * @param committed state read from a separate transaction during the call
   */
  record Call(
          Operation operation,
          StoreLegacy sent,
          StoreLegacy committed
  ) {}

  @Alternative
  @Priority(1)
  @ApplicationScoped
  public static class RecordingGateway extends LegacyStoreManagerGateway {

    final List<Call> calls = new ArrayList<>();

    public List<Call> calls() {
      return calls;
    }

    @Override
    public void createStoreOnLegacySystem(Store store) {
      recordCall(store, Operation.CREATE);
    }

    @Override
    public void updateStoreOnLegacySystem(Store store) {
      recordCall(store, Operation.UPDATE);
    }

    private void recordCall(Store store, Operation operation) {
      var committed =
          QuarkusTransaction.requiringNew()
              .call(
                  () -> {
                    Store entity = Store.findById(store.id);
                    return entity == null ? null : snapshot(entity);
                  });
      calls.add(new Call(
              operation,
              snapshot(store),
              committed
      ));
    }
  }
}
