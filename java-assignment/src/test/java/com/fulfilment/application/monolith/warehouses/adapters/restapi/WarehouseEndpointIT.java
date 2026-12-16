package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.equalTo;

import io.quarkus.test.junit.QuarkusIntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusIntegrationTest
public class WarehouseEndpointIT {

  @Test
  public void testReplacementPreservesHistoryAndUsesFinalCapacity() {
    var previousId =
        given()
            .contentType("application/json")
            .body(
                Map.of(
                        "businessUnitCode",
                        "IT.REPLACE",
                        "location",
                        "EINDHOVEN-001",
                        "capacity",
                        60,
                        "stock",
                        10
                ))
            .post("warehouse")
            .then()
            .statusCode(201)
            .extract()
            .path("id");
    var newId =
        given()
            .contentType("application/json")
            .body(
                Map.of(
                        "businessUnitCode",
                        "IT.REPLACE",
                        "location",
                        "EINDHOVEN-001",
                        "capacity",
                        70,
                        "stock",
                        10
                ))
            .post("warehouse/IT.REPLACE/replacement")
            .then()
            .statusCode(200)
            .extract()
            .path("id");
    org.junit.jupiter.api.Assertions.assertNotEquals(previousId, newId);
    given().get("warehouse/" + previousId).then().statusCode(404);
    given()
        .get("warehouse/" + newId)
        .then()
        .statusCode(200)
        .body("capacity", equalTo(70))
        .body("stock", equalTo(10));
    given()
        .get("warehouse")
        .then()
        .statusCode(200)
        .body("findAll { it.businessUnitCode == 'IT.REPLACE' }.size()", equalTo(1))
        .body("find { it.businessUnitCode == 'IT.REPLACE' }.id", equalTo(newId));
  }

  @Test
  public void testSimpleListWarehouses() {

    final String path = "warehouse";

    // List all, should have all 3 products the database has initially:
    given()
        .when()
        .get(path)
        .then()
        .statusCode(200)
        .body(containsString("MWH.001"), containsString("MWH.012"), containsString("MWH.023"))
        .body("find { it.businessUnitCode == 'MWH.001' }.id", equalTo("1"));
  }

  @Test
  public void testSimpleCheckingArchivingWarehouses() {
    var id =
        given()
            .contentType("application/json")
            .body(
                Map.of(
                        "businessUnitCode",
                        "IT.ARCHIVE",
                        "location",
                        "HELMOND-001",
                        "capacity",
                        20,
                        "stock",
                        10
                ))
            .when()
            .post("warehouse")
            .then()
            .statusCode(201)
            .extract()
            .path("id");

    given()
        .get("warehouse/" + id)
        .then()
        .statusCode(200)
        .body("id", equalTo(id))
        .body("stock", equalTo(10));
    given()
        .get("warehouse")
        .then()
        .statusCode(200)
        .body("findAll { it.businessUnitCode == 'IT.ARCHIVE' }.size()", equalTo(1));

    given().delete("warehouse/" + id).then().statusCode(204);
    given().delete("warehouse/" + id).then().statusCode(404);

    given()
        .get("warehouse")
        .then()
        .statusCode(200)
        .body("findAll { it.businessUnitCode == 'IT.ARCHIVE' }.size()", equalTo(0));
    given().get("warehouse/" + id).then().statusCode(404);
  }
}
