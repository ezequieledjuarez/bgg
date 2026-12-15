package org.ecommerce.bgg.contract;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ProductsOpenApiTest {

    private static final String PRODUCTS_PATH = "/api/v1/products";
    private static final String PRODUCT_DETAIL_PATH = "/api/v1/products/{slug}";
    private static final String ADMIN_PRODUCTS_PATH = "/api/v1/admin/products";
    private static final String ADMIN_PRODUCT_PATH = "/api/v1/admin/products/{id}";

    @Test
    void exposesEveryProductsOperation() {
        JsonPath openApi = openApi();

        assertTrue(openApi.getString("openapi").startsWith("3."));

        Map<String, Object> paths = openApi.getMap("paths");
        assertTrue(paths.keySet().containsAll(List.of(
                PRODUCTS_PATH,
                PRODUCT_DETAIL_PATH,
                ADMIN_PRODUCTS_PATH,
                ADMIN_PRODUCT_PATH)));

        operation(paths, PRODUCTS_PATH, "get");
        operation(paths, PRODUCT_DETAIL_PATH, "get");
        operation(paths, ADMIN_PRODUCTS_PATH, "get");
        operation(paths, ADMIN_PRODUCTS_PATH, "post");
        operation(paths, ADMIN_PRODUCT_PATH, "get");
        operation(paths, ADMIN_PRODUCT_PATH, "put");
        operation(paths, ADMIN_PRODUCT_PATH, "delete");
    }

    @Test
    void declaresBearerJwtSecurityScheme() {
        Map<String, Object> schemes = openApi().getMap("components.securitySchemes");

        assertNotNull(schemes.get("bearerAuth"));

        @SuppressWarnings("unchecked")
        Map<String, Object> bearerAuth = (Map<String, Object>) schemes.get("bearerAuth");
        assertEquals("http", bearerAuth.get("type"));
        assertEquals("bearer", bearerAuth.get("scheme"));
        assertEquals("JWT", bearerAuth.get("bearerFormat"));
    }

    @Test
    void protectsEveryAdminOperationWithBearerAuth() {
        Map<String, Object> paths = openApi().getMap("paths");

        List<Operation> adminOperations = List.of(
                new Operation(ADMIN_PRODUCTS_PATH, "get"),
                new Operation(ADMIN_PRODUCTS_PATH, "post"),
                new Operation(ADMIN_PRODUCT_PATH, "get"),
                new Operation(ADMIN_PRODUCT_PATH, "put"),
                new Operation(ADMIN_PRODUCT_PATH, "delete"));

        for (Operation adminOperation : adminOperations) {
            assertTrue(
                    requiresBearer(operation(paths, adminOperation.path(), adminOperation.method())),
                    "%s %s requires bearerAuth".formatted(adminOperation.method(), adminOperation.path()));
        }
    }

    @Test
    void leavesPublicOperationsOpen() {
        Map<String, Object> paths = openApi().getMap("paths");

        assertFalse(
                requiresBearer(operation(paths, PRODUCTS_PATH, "get")),
                "public browse must not require bearerAuth");
        assertFalse(
                requiresBearer(operation(paths, PRODUCT_DETAIL_PATH, "get")),
                "public detail must not require bearerAuth");
    }

    private static JsonPath openApi() {
        return given()
                .accept("application/json")
                .when().get("/q/openapi")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> operation(Map<String, Object> paths, String path, String method) {
        Map<String, Object> pathItem = (Map<String, Object>) paths.get(path);
        assertNotNull(pathItem, "OpenAPI path %s".formatted(path));

        Map<String, Object> operation = (Map<String, Object>) pathItem.get(method);
        assertNotNull(operation, "OpenAPI operation %s %s".formatted(method, path));

        return operation;
    }

    private static boolean requiresBearer(Map<String, Object> operation) {
        Object security = operation.get("security");
        if (!(security instanceof List<?> requirements)) {
            return false;
        }

        return requirements.stream()
                .anyMatch(requirement -> requirement instanceof Map<?, ?> map
                        && map.containsKey("bearerAuth"));
    }

    private record Operation(String path, String method) {
    }
}
