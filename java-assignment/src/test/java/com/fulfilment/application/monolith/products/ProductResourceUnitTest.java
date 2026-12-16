package com.fulfilment.application.monolith.products;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.quarkus.panache.common.Sort;
import jakarta.ws.rs.WebApplicationException;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

/** Tests product resource behavior independently of HTTP, CDI, and persistence. */
class ProductResourceUnitTest {

  private ProductResource resource;
  private ProductRepository repository;

  /** Creates an isolated resource with a mocked repository for each test. */
  @BeforeEach
  void setUp() {
    repository = mock(ProductRepository.class);
    resource = new ProductResource();
    resource.productRepository = repository;
  }

  /** Requests products in name order and returns the repository result. */
  @Test
  void listsProductsSortedByName() {
    var products = List.of(new Product("Desk"));
    when(repository.listAll(any(Sort.class))).thenReturn(products);

    assertSame(products, resource.get());

    var sort = ArgumentCaptor.forClass(Sort.class);
    verify(repository).listAll(sort.capture());
    assertEquals("name", sort.getValue().getColumns().get(0).getName());
    assertEquals(Sort.Direction.Ascending, sort.getValue().getColumns().get(0).getDirection());
  }

  /** Returns the requested product without changing it. */
  @Test
  void readsExistingProduct() {
    var product = new Product("Desk");
    when(repository.findById(42L)).thenReturn(product);

    assertSame(product, resource.getSingle(42L));
  }

  /** Persists a new product and returns its representation with status 201. */
  @Test
  void createsProduct() {
    var product = new Product("Desk");

    try (var response = resource.create(product)) {
      assertEquals(201, response.getStatus());
      assertSame(product, response.getEntity());
    }
    verify(repository).persist(product);
  }

  /** Rejects a client-supplied ID before accessing persistence. */
  @Test
  void rejectsCreationWithId() {
    var product = new Product("Desk");
    product.id = 42L;

    var failure = assertThrows(WebApplicationException.class, () -> resource.create(product));

    assertEquals(422, failure.getResponse().getStatus());
    verifyNoInteractions(repository);
  }

  /** Copies every editable field into the existing entity and persists that entity. */
  @Test
  void updatesExistingProduct() {
    var existing = new Product("Old desk");
    existing.id = 42L;
    var request = new Product("New desk");
    request.description = "Oak";
    request.price = new BigDecimal("125.50");
    request.stock = 7;
    when(repository.findById(42L)).thenReturn(existing);

    assertSame(existing, resource.update(42L, request));

    assertEquals(42L, existing.id);
    assertEquals(request.name, existing.name);
    assertEquals(request.description, existing.description);
    assertEquals(request.price, existing.price);
    assertEquals(request.stock, existing.stock);
    verify(repository).persist(existing);
  }

  /** Rejects a missing update name before accessing persistence. */
  @Test
  void rejectsUpdateWithoutName() {
    var request = new Product();

    var failure = assertThrows(WebApplicationException.class, () -> resource.update(42L, request));

    assertEquals(422, failure.getResponse().getStatus());
    verifyNoInteractions(repository);
  }

  /** Deletes the entity returned by the repository and responds with no content. */
  @Test
  void deletesExistingProduct() {
    var existing = new Product("Desk");
    when(repository.findById(42L)).thenReturn(existing);

    try (var response = resource.delete(42L)) {
      assertEquals(204, response.getStatus());
    }
    verify(repository).delete(existing);
  }

  /** Reports a missing product consistently for each operation requiring an existing entity. */
  @ParameterizedTest
  @EnumSource(ExistingOperation.class)
  void rejectsMissingProduct(ExistingOperation operation) {
    var failure = assertThrows(WebApplicationException.class, () -> {
      switch (operation) {
        case READ -> resource.getSingle(42L);
        case UPDATE -> resource.update(42L, new Product("Desk"));
        case DELETE -> resource.delete(42L);
      }
    });

    assertEquals(404, failure.getResponse().getStatus());
    assertEquals("Product with id of 42 does not exist.", failure.getMessage());
    verify(repository).findById(42L);
    verifyNoMoreInteractions(repository);
  }

  /** Preserves HTTP error status and maps unexpected failures to a JSON response with status 500. */
  @ParameterizedTest
  @MethodSource("errors")
  void mapsErrors(Exception failure, int expectedStatus) {
    var mapper = new ProductResource.ErrorMapper();
    mapper.objectMapper = new ObjectMapper();

    try (var response = mapper.toResponse(failure)) {
      assertEquals(expectedStatus, response.getStatus());
      var body = (ObjectNode) response.getEntity();
      assertEquals(expectedStatus, body.get("code").asInt());
      assertEquals(failure.getClass().getName(), body.get("exceptionType").asText());
      if (failure.getMessage() == null) {
        assertFalse(body.has("error"));
      } else {
        assertEquals(failure.getMessage(), body.get("error").asText());
      }
    }
  }

  /** Supplies HTTP, unexpected, and message-free failures. */
  static Stream<Arguments> errors() {
    return Stream.of(
            Arguments.of(new WebApplicationException("Missing", 404), 404),
            Arguments.of(new IllegalStateException("Unavailable"), 500),
            Arguments.of(new RuntimeException(), 500)
    );
  }

  private enum ExistingOperation {
    READ,
    UPDATE,
    DELETE
  }
}
