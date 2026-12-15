package org.ecommerce.bgg.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.ecommerce.bgg.model.Product;
import org.ecommerce.bgg.repository.ProductRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AdminProductControllerTest {

    private static final String ADMIN = "catalog-admin";

    @Inject
    ProductRepository repository;

    @BeforeEach
    void cleanBefore() {
        QuarkusTransaction.requiringNew().run(() -> Product.deleteAll());
    }

    @AfterEach
    void cleanAfter() {
        QuarkusTransaction.requiringNew().run(() -> Product.deleteAll());
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void createsAProductAndReturnsTheAdminRepresentation() {
        given()
                .contentType("application/json")
                .body(payload("BGG-ADMIN-1", "admin-game"))
                .when().post("/api/v1/admin/products")
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("sku", is("BGG-ADMIN-1"))
                .body("slug", is("admin-game"))
                .body("name", is("Admin Game"))
                .body("description", is("Managed by admin"))
                .body("price", is(29.99f))
                .body("stock", is(7))
                .body("publisher", is("Publisher"))
                .body("publicationYear", is(2020))
                .body("minPlayers", is(2))
                .body("maxPlayers", is(4))
                .body("playingTimeMinutes", is(60))
                .body("weightGrams", is(900))
                .body("language", is("es"))
                .body("categories", contains("Strategy"))
                .body("tags", contains("new"))
                .body("active", is(true))
                .body("createdAt", notNullValue())
                .body("updatedAt", notNullValue());

        given()
                .when().get("/api/v1/products/admin-game")
                .then()
                .statusCode(200)
                .body("name", is("Admin Game"));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void createsAnActiveProductWhenActiveIsOmitted() {
        Map<String, Object> payload = payload("BGG-ADMIN-DEFAULT", "admin-default");
        payload.remove("active");

        given()
                .contentType("application/json")
                .body(payload)
                .when().post("/api/v1/admin/products")
                .then()
                .statusCode(201)
                .body("active", is(true));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void listsActiveAndInactiveProductsWithPaginationAndSort() {
        persist(product("BGG-LIST-1", "list-one", "Alpha", "10.00", true));
        persist(product("BGG-LIST-2", "list-two", "Beta", "30.00", false));
        persist(product("BGG-LIST-3", "list-three", "Gamma", "20.00", true));

        given()
                .queryParam("sort", "name")
                .queryParam("page", 0)
                .queryParam("size", 2)
                .when().get("/api/v1/admin/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Alpha", "Beta"))
                .body("content.active", contains(true, false))
                .body("page", is(0))
                .body("size", is(2))
                .body("totalElements", is(3))
                .body("totalPages", is(2));

        given()
                .queryParam("sort", "price_asc")
                .when().get("/api/v1/admin/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Alpha", "Gamma", "Beta"));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void returnsAdminDetailIncludingInactiveProducts() {
        Product inactive = persist(product("BGG-DETAIL-1", "inactive-detail", "Inactive", "10.00", false));

        given()
                .when().get("/api/v1/admin/products/" + inactive.id)
                .then()
                .statusCode(200)
                .body("id", is(inactive.id.intValue()))
                .body("sku", is("BGG-DETAIL-1"))
                .body("active", is(false));

        given()
                .when().get("/api/v1/admin/products/999999")
                .then()
                .statusCode(404)
                .contentType(containsString("application/problem+json"))
                .body("status", is(404))
                .body("title", is("Not Found"));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void updatesAProductAndKeepsItsOwnSkuAndSlug() {
        long id = create(payload("BGG-UPDATE-1", "update-game"));
        Map<String, Object> update = payload("BGG-UPDATE-1", "update-game");
        update.put("name", "Updated Game");
        update.put("price", 31.50);
        update.put("active", true);

        given()
                .contentType("application/json")
                .body(update)
                .when().put("/api/v1/admin/products/" + id)
                .then()
                .statusCode(200)
                .body("id", is((int) id))
                .body("name", is("Updated Game"))
                .body("price", is(31.50f))
                .body("active", is(true));

        given()
                .when().get("/api/v1/products/update-game")
                .then()
                .statusCode(200)
                .body("name", is("Updated Game"));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void archivesIdempotentlyAndReactivatesWithPut() {
        long id = create(payload("BGG-ARCHIVE-1", "archive-game"));

        given()
                .when().delete("/api/v1/admin/products/" + id)
                .then()
                .statusCode(204);

        given()
                .when().delete("/api/v1/admin/products/" + id)
                .then()
                .statusCode(204);

        given()
                .when().get("/api/v1/admin/products/" + id)
                .then()
                .statusCode(200)
                .body("active", is(false));

        given()
                .when().get("/api/v1/products/archive-game")
                .then()
                .statusCode(404)
                .contentType(containsString("application/problem+json"));

        Map<String, Object> update = payload("BGG-ARCHIVE-1", "archive-game");
        update.put("active", true);

        given()
                .contentType("application/json")
                .body(update)
                .when().put("/api/v1/admin/products/" + id)
                .then()
                .statusCode(200)
                .body("active", is(true));

        given()
                .when().get("/api/v1/products/archive-game")
                .then()
                .statusCode(200);
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void rejectsDuplicateSkuAndSlug() {
        create(payload("BGG-DUP-1", "dup-one"));

        given()
                .contentType("application/json")
                .body(payload("BGG-DUP-1", "dup-two"))
                .when().post("/api/v1/admin/products")
                .then()
                .statusCode(409)
                .contentType(containsString("application/problem+json"))
                .body("status", is(409))
                .body("errors.field", hasItem("sku"));

        given()
                .contentType("application/json")
                .body(payload("BGG-DUP-2", "dup-one"))
                .when().post("/api/v1/admin/products")
                .then()
                .statusCode(409)
                .body("errors.field", hasItem("slug"));

        given()
                .when().get("/api/v1/admin/products")
                .then()
                .statusCode(200)
                .body("totalElements", is(1));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void rejectsMalformedJsonWithProblemDetails() {
        given()
                .contentType("application/json")
                .body("{not-json")
                .when().post("/api/v1/admin/products")
                .then()
                .statusCode(400)
                .contentType(containsString("application/problem+json"))
                .body("status", is(400))
                .body("title", is("Bad Request"));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void rejectsWrongFieldTypeWithProblemDetails() {
        given()
                .contentType("application/json")
                .body("""
                        {
                          "sku": "BGG-WRONG-TYPE",
                          "slug": "wrong-type",
                          "name": "Wrong Type",
                          "price": "not-a-number",
                          "stock": 1,
                          "weightGrams": 100
                        }
                        """)
                .when().post("/api/v1/admin/products")
                .then()
                .statusCode(400)
                .contentType(containsString("application/problem+json"))
                .body("status", is(400));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void rejectsEmptyBodyWithProblemDetails() {
        given()
                .contentType("application/json")
                .when().post("/api/v1/admin/products")
                .then()
                .statusCode(400)
                .contentType(containsString("application/problem+json"))
                .body("status", is(400))
                .body("errors.field", hasItem("body"));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void rejectsInvalidPayloadsWithFieldErrors() {
        assertBadRequest("name", "   ");
        assertBadRequest("slug", "Not A Slug");
        assertBadRequest("price", -1);
        assertBadRequest("weightGrams", 0);
        assertBadRequest("publicationYear", 3000);
        assertBadRequest("maxPlayers", 1, "minPlayers", 2);
        assertBadRequest("categories", List.of("  "));

        given()
                .when().get("/api/v1/admin/products")
                .then()
                .statusCode(200)
                .body("totalElements", is(0));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void rejectsUnknownIdForUpdateAndArchive() {
        given()
                .contentType("application/json")
                .body(payload("BGG-MISSING-1", "missing-one"))
                .when().put("/api/v1/admin/products/999999")
                .then()
                .statusCode(404)
                .contentType(containsString("application/problem+json"));

        given()
                .when().delete("/api/v1/admin/products/999999")
                .then()
                .statusCode(404)
                .contentType(containsString("application/problem+json"));
    }

    @Test
    void rejectsMissingToken() {
        given()
                .when().get("/api/v1/admin/products")
                .then()
                .statusCode(401)
                .contentType(containsString("application/problem+json"))
                .body("status", is(401));
    }

    @Test
    @TestSecurity(user = "user", roles = "user")
    void rejectsTokenWithoutCatalogAdminRole() {
        given()
                .when().get("/api/v1/admin/products")
                .then()
                .statusCode(403)
                .contentType(containsString("application/problem+json"))
                .body("status", is(403));
    }

    @Test
    @TestSecurity(user = "admin", roles = ADMIN)
    void rejectsInvalidPaginationAndSort() {
        assertBadQuery("?page=-1", "page");
        assertBadQuery("?size=0", "size");
        assertBadQuery("?size=101", "size");
        assertBadQuery("?sort=bogus", "sort");
    }

    private long create(Map<String, Object> payload) {
        return given()
                .contentType("application/json")
                .body(payload)
                .when().post("/api/v1/admin/products")
                .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");
    }

    private void assertBadRequest(String field, Object value) {
        Map<String, Object> payload = payload("BGG-INVALID-" + field, "invalid-" + field.toLowerCase());
        payload.put(field, value);
        assertBadRequest(payload, field);
    }

    private void assertBadRequest(String field, Object value, String otherField, Object otherValue) {
        Map<String, Object> payload = payload("BGG-INVALID-" + field, "invalid-" + field.toLowerCase());
        payload.put(field, value);
        payload.put(otherField, otherValue);
        assertBadRequest(payload, field);
    }

    private void assertBadRequest(Map<String, Object> payload, String field) {
        given()
                .contentType("application/json")
                .body(payload)
                .when().post("/api/v1/admin/products")
                .then()
                .statusCode(400)
                .contentType(containsString("application/problem+json"))
                .body("status", is(400))
                .body("title", is("Bad Request"))
                .body("errors.field", hasItem(field))
                .body("instance", notNullValue());
    }

    private void assertBadQuery(String query, String field) {
        given()
                .when().get("/api/v1/admin/products" + query)
                .then()
                .statusCode(400)
                .contentType(containsString("application/problem+json"))
                .body("errors.field", hasItem(field));
    }

    private Product persist(Product product) {
        QuarkusTransaction.requiringNew().run(() -> repository.save(product));
        return product;
    }

    private static Product product(String sku, String slug, String name, String price, boolean active) {
        Product product = new Product();
        product.sku = sku;
        product.slug = slug;
        product.name = name;
        product.price = new BigDecimal(price);
        product.stock = 5;
        product.weightGrams = 1000;
        product.active = active;
        return product;
    }

    private static Map<String, Object> payload(String sku, String slug) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("sku", sku);
        payload.put("slug", slug);
        payload.put("name", "Admin Game");
        payload.put("description", "Managed by admin");
        payload.put("price", 29.99);
        payload.put("stock", 7);
        payload.put("publisher", "Publisher");
        payload.put("publicationYear", 2020);
        payload.put("minPlayers", 2);
        payload.put("maxPlayers", 4);
        payload.put("playingTimeMinutes", 60);
        payload.put("weightGrams", 900);
        payload.put("language", "es");
        payload.put("categories", List.of("Strategy"));
        payload.put("tags", List.of("new"));
        payload.put("active", true);
        return payload;
    }
}
