package org.ecommerce.bgg.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import org.ecommerce.bgg.model.Product;
import org.ecommerce.bgg.repository.ProductRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ProductControllerTest {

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
    void browseReturnsOnlyActiveProductsInNameOrder() {
        persistAll(List.of(
                product("SKU-1", "azul", "Azul", "29999", true),
                product("SKU-2", "catan", "Catan", "34999", true),
                product("SKU-3", "brass", "Brass", "39999", false)));

        given()
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content", hasSize(2))
                .body("content.name", contains("Azul", "Catan"))
                .body("page", is(0))
                .body("size", is(20))
                .body("totalElements", is(2))
                .body("totalPages", is(1));
    }

    @Test
    void summaryIncludesAllFields() {
        persistAll(List.of(fullProduct()));

        given()
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content[0].id", notNullValue())
                .body("content[0].slug", is("catan"))
                .body("content[0].name", is("Catan"))
                .body("content[0].price", is(39.95f))
                .body("content[0].stock", is(12))
                .body("content[0].publisher", is("Kosmos"))
                .body("content[0].publicationYear", is(1995))
                .body("content[0].minPlayers", is(3))
                .body("content[0].maxPlayers", is(4))
                .body("content[0].playingTimeMinutes", is(60))
                .body("content[0].weightGrams", is(1000))
                .body("content[0].language", is("es"))
                .body("content[0].categories", contains("Family", "Strategy"))
                .body("content[0].tags", contains("classic", "trade"));
    }

    @Test
    void summaryHandlesAbsentOptionalFields() {
        persistAll(List.of(product("SKU-MIN", "minimal", "Minimal", "10.00", true)));

        given()
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content[0].publisher", nullValue())
                .body("content[0].publicationYear", nullValue())
                .body("content[0].minPlayers", nullValue())
                .body("content[0].maxPlayers", nullValue())
                .body("content[0].playingTimeMinutes", nullValue())
                .body("content[0].language", nullValue())
                .body("content[0].categories", hasSize(0))
                .body("content[0].tags", hasSize(0));
    }

    @Test
    void detailReturnsActiveProductShapeWithoutInternalFields() {
        persist(fullProduct());

        given()
                .when().get("/api/v1/products/catan")
                .then()
                .statusCode(200)
                .body("id", notNullValue())
                .body("slug", is("catan"))
                .body("name", is("Catan"))
                .body("description", is("Trade, build, settle."))
                .body("price", is(39.95f))
                .body("stock", is(12))
                .body("publisher", is("Kosmos"))
                .body("publicationYear", is(1995))
                .body("minPlayers", is(3))
                .body("maxPlayers", is(4))
                .body("playingTimeMinutes", is(60))
                .body("weightGrams", is(1000))
                .body("language", is("es"))
                .body("categories", contains("Family", "Strategy"))
                .body("tags", contains("classic", "trade"))
                .body("sku", nullValue())
                .body("active", nullValue())
                .body("createdAt", nullValue())
                .body("updatedAt", nullValue());
    }

    @Test
    void detailHandlesAbsentOptionalFields() {
        persist(product("SKU-MIN-DETAIL", "minimal-detail", "Minimal", "10.00", true));

        given()
                .when().get("/api/v1/products/minimal-detail")
                .then()
                .statusCode(200)
                .body("description", nullValue())
                .body("publisher", nullValue())
                .body("publicationYear", nullValue())
                .body("minPlayers", nullValue())
                .body("maxPlayers", nullValue())
                .body("playingTimeMinutes", nullValue())
                .body("language", nullValue())
                .body("categories", hasSize(0))
                .body("tags", hasSize(0));
    }

    @Test
    void detailReturnsNotFoundForUnknownSlug() {
        given()
                .when().get("/api/v1/products/does-not-exist")
                .then()
                .statusCode(404)
                .contentType(containsString("application/problem+json"))
                .body("status", is(404))
                .body("title", is("Not Found"))
                .body("detail", is("Product not found"))
                .body("instance", notNullValue())
                .body("id", nullValue())
                .body("slug", nullValue());
    }

    @Test
    void detailReturnsNotFoundForInactiveProduct() {
        Product inactive = fullProduct();
        inactive.sku = "SKU-RETIRED";
        inactive.slug = "retired";
        inactive.active = false;
        persist(inactive);

        given()
                .when().get("/api/v1/products/retired")
                .then()
                .statusCode(404)
                .contentType(containsString("application/problem+json"))
                .body("status", is(404))
                .body("title", is("Not Found"))
                .body("detail", is("Product not found"))
                .body("id", nullValue())
                .body("slug", nullValue());
    }

    @Test
    void returnsEmptyPageWhenCatalogIsEmpty() {
        given()
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content", hasSize(0))
                .body("page", is(0))
                .body("size", is(20))
                .body("totalElements", is(0))
                .body("totalPages", is(0));
    }

    @Test
    void paginatesWithConsistentTotals() {
        for (int index = 1; index <= 5; index++) {
            persist(product(
                    "SKU-P" + index,
                    "game-" + index,
                    String.format("Game %02d", index),
                    "1000",
                    true));
        }

        given()
                .queryParam("page", 0)
                .queryParam("size", 2)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Game 01", "Game 02"))
                .body("page", is(0))
                .body("size", is(2))
                .body("totalElements", is(5))
                .body("totalPages", is(3));

        given()
                .queryParam("page", 1)
                .queryParam("size", 2)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Game 03", "Game 04"))
                .body("totalElements", is(5))
                .body("totalPages", is(3));

        given()
                .queryParam("page", 2)
                .queryParam("size", 2)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Game 05"))
                .body("totalElements", is(5))
                .body("totalPages", is(3));

        given()
                .queryParam("page", 3)
                .queryParam("size", 2)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content", hasSize(0))
                .body("totalElements", is(5))
                .body("totalPages", is(3));
    }

    @Test
    void defaultsToTwentyPerPage() {
        for (int index = 1; index <= 21; index++) {
            persist(product(
                    "SKU-D" + index,
                    "default-" + index,
                    String.format("Game %02d", index),
                    "1000",
                    true));
        }

        given()
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content", hasSize(20))
                .body("size", is(20))
                .body("totalElements", is(21))
                .body("totalPages", is(2));
    }

    @Test
    void acceptsSizeBoundaries() {
        persistAll(List.of(
                product("SKU-B1", "boundary-1", "One", "1000", true),
                product("SKU-B2", "boundary-2", "Two", "2000", true)));

        given()
                .queryParam("size", 1)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content", hasSize(1))
                .body("size", is(1));

        given()
                .queryParam("size", 100)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content", hasSize(2))
                .body("size", is(100));
    }

    @Test
    void sortsByNameCaseInsensitively() {
        persistAll(List.of(
                product("SKU-N1", "beta", "beta", "2000", true),
                product("SKU-N2", "alpha", "Alpha", "3000", true),
                product("SKU-N3", "gamma", "Gamma", "1000", true)));

        given()
                .queryParam("sort", "name")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Alpha", "beta", "Gamma"));
    }

    @Test
    void sortsByPrice() {
        persistAll(List.of(
                product("SKU-S1", "alpha", "Alpha", "3000", true),
                product("SKU-S2", "beta", "Beta", "1000", true),
                product("SKU-S3", "gamma", "Gamma", "2000", true)));

        given()
                .queryParam("sort", "price_asc")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Beta", "Gamma", "Alpha"));

        given()
                .queryParam("sort", "price_desc")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Alpha", "Gamma", "Beta"));
    }

    @Test
    void sortsByNewest() throws InterruptedException {
        persist(product("SKU-T1", "beta", "Beta", "1000", true));
        Thread.sleep(3);
        persist(product("SKU-T2", "alpha", "Alpha", "2000", true));
        Thread.sleep(3);
        persist(product("SKU-T3", "gamma", "Gamma", "3000", true));

        given()
                .queryParam("sort", "newest")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Gamma", "Alpha", "Beta"));
    }

    @Test
    void keepsTiesStableAcrossPages() {
        persist(product("SKU-TIE1", "tie-1", "Same", "1000", true));
        persist(product("SKU-TIE2", "tie-2", "Same", "2000", true));
        persist(product("SKU-TIE3", "tie-3", "Same", "3000", true));

        given()
                .queryParam("sort", "name")
                .queryParam("page", 0)
                .queryParam("size", 2)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.slug", contains("tie-1", "tie-2"));

        given()
                .queryParam("sort", "name")
                .queryParam("page", 1)
                .queryParam("size", 2)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.slug", contains("tie-3"));
    }

    @Test
    void searchesByNameAndPublisherCaseInsensitively() {
        persistCatalog();

        given()
                .queryParam("q", "catan")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Catan"))
                .body("totalElements", is(1));

        given()
                .queryParam("q", "KOSMOS")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Catan"));

        given()
                .queryParam("q", "next move")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Azul"));
    }

    @Test
    void filtersByCategoryTagLanguageAndYear() {
        persistCatalog();

        given()
                .queryParam("category", "estrategia")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", containsInAnyOrder("Catan", "Brass"))
                .body("totalElements", is(2));

        given()
                .queryParam("tag", "clasico")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", containsInAnyOrder("Catan", "Brass"))
                .body("totalElements", is(2));

        given()
                .queryParam("language", "es")
                .queryParam("year", 1995)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Catan"))
                .body("totalElements", is(1));
    }

    @Test
    void filtersByInclusivePriceAndPlayerCount() {
        persistCatalog();

        given()
                .queryParam("minPrice", "30.00")
                .queryParam("maxPrice", "35.00")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Azul", "Catan"))
                .body("totalElements", is(2));

        given()
                .queryParam("players", 2)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Azul", "Brass"))
                .body("totalElements", is(2));

        given()
                .queryParam("players", 5)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content", hasSize(0))
                .body("totalElements", is(0));
    }

    @Test
    void combinesFiltersWithPagination() {
        persistCatalog();
        persist(filteredProduct(
                "SKU-HAVRE",
                "le-havre",
                "Le Havre",
                "Lookout Games",
                "40.00",
                1,
                5,
                2008,
                "es",
                List.of("estrategia"),
                List.of("clasico"),
                true));

        given()
                .queryParam("category", "estrategia")
                .queryParam("tag", "clasico")
                .queryParam("language", "es")
                .queryParam("sort", "name")
                .queryParam("page", 0)
                .queryParam("size", 1)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Catan"))
                .body("totalElements", is(2))
                .body("totalPages", is(2));

        given()
                .queryParam("category", "estrategia")
                .queryParam("tag", "clasico")
                .queryParam("language", "es")
                .queryParam("sort", "name")
                .queryParam("page", 1)
                .queryParam("size", 1)
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("Le Havre"))
                .body("totalElements", is(2))
                .body("totalPages", is(2));
    }

    @Test
    void rejectsInvalidFilters() {
        assertBadRequest("/api/v1/products?minPrice=abc", "minPrice");
        assertBadRequest("/api/v1/products?maxPrice=abc", "maxPrice");
        assertBadRequest("/api/v1/products?minPrice=-1", "minPrice");
        assertBadRequest("/api/v1/products?maxPrice=-1", "maxPrice");
        assertBadRequest("/api/v1/products?minPrice=40&maxPrice=30", "maxPrice");
        assertBadRequest("/api/v1/products?players=0", "players");
        assertBadRequest("/api/v1/products?players=abc", "players");
        assertBadRequest("/api/v1/products?year=999", "year");
        assertBadRequest("/api/v1/products?year=3000", "year");
        assertBadRequest("/api/v1/products?year=abc", "year");
        assertBadRequest("/api/v1/products?q=" + "a".repeat(201), "q");
        assertBadRequest("/api/v1/products?category=" + "a".repeat(81), "category");
        assertBadRequest("/api/v1/products?tag=" + "a".repeat(61), "tag");
        assertBadRequest("/api/v1/products?language=" + "a".repeat(41), "language");
    }

    @Test
    void returnsEmptyPageWhenNoProductMatchesFilters() {
        persistCatalog();

        given()
                .queryParam("q", "zzz")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content", hasSize(0))
                .body("totalElements", is(0))
                .body("totalPages", is(0));
    }

    @Test
    void treatsLikeWildcardsLiterally() {
        persistAll(List.of(
                product("SKU-PCT", "percent", "100% Fun", "1000", true),
                product("SKU-PLAIN", "plain", "100 Fun", "1000", true),
                product("SKU-UNDER", "under", "A_B", "1000", true),
                product("SKU-X", "x", "AXB", "1000", true)));

        given()
                .queryParam("q", "100%")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("100% Fun"));

        given()
                .queryParam("q", "A_B")
                .when().get("/api/v1/products")
                .then()
                .statusCode(200)
                .body("content.name", contains("A_B"));
    }

    @Test
    void rejectsInvalidPaginationAndSort() {
        assertBadRequest("/api/v1/products?page=-1", "page");
        assertBadRequest("/api/v1/products?size=0", "size");
        assertBadRequest("/api/v1/products?size=101", "size");
        assertBadRequest("/api/v1/products?page=abc", "page");
        assertBadRequest("/api/v1/products?size=abc", "size");
        assertBadRequest("/api/v1/products?sort=bogus", "sort");
    }

    private void persistCatalog() {
        persistAll(List.of(
                filteredProduct(
                        "SKU-CATAN",
                        "catan",
                        "Catan",
                        "Kosmos",
                        "35.00",
                        3,
                        4,
                        1995,
                        "es",
                        List.of("estrategia", "familia"),
                        List.of("clasico"),
                        true),
                filteredProduct(
                        "SKU-AZUL",
                        "azul",
                        "Azul",
                        "Next Move Games",
                        "30.00",
                        2,
                        4,
                        2017,
                        "es",
                        List.of("abstracto"),
                        List.of("familiar"),
                        true),
                filteredProduct(
                        "SKU-BRASS",
                        "brass",
                        "Brass",
                        "Roxley",
                        "45.00",
                        2,
                        4,
                        2018,
                        "en",
                        List.of("estrategia"),
                        List.of("clasico"),
                        true),
                filteredProduct(
                        "SKU-CATAN-LEGACY",
                        "catan-legacy",
                        "Catan Legacy",
                        "Kosmos",
                        "35.00",
                        3,
                        4,
                        1995,
                        "es",
                        List.of("estrategia"),
                        List.of("clasico"),
                        false)));
    }

    private static Product filteredProduct(
            String sku,
            String slug,
            String name,
            String publisher,
            String price,
            Integer minPlayers,
            Integer maxPlayers,
            Integer year,
            String language,
            List<String> categories,
            List<String> tags,
            boolean active) {
        Product product = product(sku, slug, name, price, active);
        product.publisher = publisher;
        product.minPlayers = minPlayers;
        product.maxPlayers = maxPlayers;
        product.publicationYear = year;
        product.language = language;
        product.categories = new LinkedHashSet<>(categories);
        product.tags = new LinkedHashSet<>(tags);
        return product;
    }

    private static void assertBadRequest(String path, String field) {
        given()
                .when().get(path)
                .then()
                .statusCode(400)
                .contentType(containsString("application/problem+json"))
                .body("status", is(400))
                .body("title", is("Bad Request"))
                .body("errors.field", hasItem(field))
                .body("instance", notNullValue())
                .body("content", nullValue());
    }

    private Product persist(Product product) {
        QuarkusTransaction.requiringNew().run(() -> repository.save(product));
        return product;
    }

    private void persistAll(List<Product> products) {
        QuarkusTransaction.requiringNew().run(() -> {
            for (Product product : products) {
                repository.save(product);
            }
        });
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

    private static Product fullProduct() {
        Product product = product("SKU-FULL", "catan", "Catan", "39.95", true);
        product.description = "Trade, build, settle.";
        product.stock = 12;
        product.publisher = "Kosmos";
        product.publicationYear = 1995;
        product.minPlayers = 3;
        product.maxPlayers = 4;
        product.playingTimeMinutes = 60;
        product.language = "es";
        product.categories = new LinkedHashSet<>(List.of("Strategy", "Family"));
        product.tags = new LinkedHashSet<>(List.of("classic", "trade"));
        return product;
    }
}
