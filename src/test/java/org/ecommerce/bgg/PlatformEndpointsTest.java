package org.ecommerce.bgg;

import static io.restassured.RestAssured.given;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

@QuarkusTest
class PlatformEndpointsTest {

    @Test
    void healthEndpointIsReady() {
        given()
                .when().get("/q/health")
                .then()
                .statusCode(200);
    }

    @Test
    void metricsEndpointIsAvailable() {
        given()
                .when().get("/q/metrics")
                .then()
                .statusCode(200);
    }

    @Test
    void openApiEndpointIsAvailable() {
        given()
                .when().get("/q/openapi")
                .then()
                .statusCode(200);
    }

    @Test
    void swaggerUiEndpointIsAvailable() {
        given()
                .redirects().follow(true)
                .when().get("/q/swagger-ui")
                .then()
                .statusCode(200);
    }
}
