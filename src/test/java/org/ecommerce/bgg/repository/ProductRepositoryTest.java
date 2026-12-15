package org.ecommerce.bgg.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.ecommerce.bgg.model.Product;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ProductRepositoryTest {

    @Inject
    ProductRepository repository;

    @Inject
    EntityManager entityManager;

    @Test
    @TestTransaction
    void roundTripPreservesAllFieldsAndCollections() {
        Product product = completeProduct("BGG-US1-ROUND", "catan");
        Product saved = repository.save(product);
        entityManager.flush();
        Long id = saved.id;
        entityManager.clear();

        Product reloaded = repository.findById(id).orElseThrow();

        assertEquals("BGG-US1-ROUND", reloaded.sku);
        assertEquals("catan", reloaded.slug);
        assertEquals("Catan", reloaded.name);
        assertEquals("Trade, build, settle.", reloaded.description);
        assertEquals(new BigDecimal("34999.00"), reloaded.price);
        assertEquals(7, reloaded.stock);
        assertEquals("Kosmos", reloaded.publisher);
        assertEquals(1995, reloaded.publicationYear);
        assertEquals(3, reloaded.minPlayers);
        assertEquals(4, reloaded.maxPlayers);
        assertEquals(60, reloaded.playingTimeMinutes);
        assertEquals(1200, reloaded.weightGrams);
        assertEquals("Spanish", reloaded.language);
        assertTrue(reloaded.active);
        assertNotNull(reloaded.createdAt);
        assertNotNull(reloaded.updatedAt);
        assertEquals(Set.of("Family", "Strategy"), reloaded.categories);
        assertEquals(Set.of("classic", "trade"), reloaded.tags);
    }

    @Test
    @TestTransaction
    void optionalFieldsStayAbsent() {
        Product product = requiredProduct("BGG-US1-MIN", "minimal");
        Product saved = repository.save(product);
        entityManager.flush();
        Long id = saved.id;
        entityManager.clear();

        Product reloaded = repository.findById(id).orElseThrow();

        assertNull(reloaded.description);
        assertNull(reloaded.publisher);
        assertNull(reloaded.publicationYear);
        assertNull(reloaded.minPlayers);
        assertNull(reloaded.maxPlayers);
        assertNull(reloaded.playingTimeMinutes);
        assertNull(reloaded.language);
        assertEquals(0, reloaded.stock);
        assertTrue(reloaded.active);
        assertTrue(reloaded.categories.isEmpty());
        assertTrue(reloaded.tags.isEmpty());
    }

    @Test
    @TestTransaction
    void inactiveProductIsStillRetrievableById() {
        Product product = requiredProduct("BGG-US1-INACTIVE", "inactive");
        product.active = false;
        Product saved = repository.save(product);
        entityManager.flush();
        Long id = saved.id;
        entityManager.clear();

        Product reloaded = repository.findById(id).orElseThrow();

        assertFalse(reloaded.active);
        assertTrue(repository.findActiveBySlug("inactive").isEmpty());
    }

    @Test
    @TestTransaction
    void activeSlugLookupAndExistenceChecks() {
        repository.save(requiredProduct("BGG-US1-EXISTS", "exists"));
        entityManager.flush();

        assertTrue(repository.existsBySku("BGG-US1-EXISTS"));
        assertTrue(repository.existsBySlug("exists"));
        assertTrue(repository.findActiveBySlug("exists").isPresent());

        assertFalse(repository.existsBySku("BGG-UNKNOWN"));
        assertFalse(repository.existsBySlug("unknown"));
        assertTrue(repository.findActiveBySlug("unknown").isEmpty());
    }

    @Test
    @TestTransaction
    void activeSlugLookupFetchesCollections() {
        Product product = completeProduct("BGG-US4-FETCH", "fetch-detail");
        repository.save(product);
        entityManager.flush();
        entityManager.clear();

        Product reloaded = repository.findActiveBySlug("fetch-detail").orElseThrow();

        assertEquals(Set.of("Family", "Strategy"), reloaded.categories);
        assertEquals(Set.of("classic", "trade"), reloaded.tags);
    }

    @Test
    @TestTransaction
    void duplicateSkuIsRejected() {
        repository.save(requiredProduct("BGG-US2-DUP-SKU", "dup-sku-a"));
        entityManager.flush();

        Product duplicate = requiredProduct("BGG-US2-DUP-SKU", "dup-sku-b");

        assertThrows(PersistenceException.class, () -> {
            repository.save(duplicate);
            entityManager.flush();
        });
        entityManager.clear();
    }

    @Test
    @TestTransaction
    void duplicateSlugIsRejected() {
        repository.save(requiredProduct("BGG-US2-DUP-SLUG-A", "dup-slug"));
        entityManager.flush();

        Product duplicate = requiredProduct("BGG-US2-DUP-SLUG-B", "dup-slug");

        assertThrows(PersistenceException.class, () -> {
            repository.save(duplicate);
            entityManager.flush();
        });
        entityManager.clear();
    }

    @Test
    @TestTransaction
    void negativePriceIsRejected() {
        assertRejected(product -> product.price = new BigDecimal("-1.00"));
    }

    @Test
    @TestTransaction
    void negativeStockIsRejected() {
        assertRejected(product -> product.stock = -1);
    }

    @Test
    @TestTransaction
    void nonPositiveWeightIsRejected() {
        assertRejected(product -> product.weightGrams = 0);
    }

    @Test
    @TestTransaction
    void nonPositiveMinPlayersIsRejected() {
        assertRejected(product -> product.minPlayers = 0);
    }

    @Test
    @TestTransaction
    void nonPositivePlayingTimeIsRejected() {
        assertRejected(product -> product.playingTimeMinutes = 0);
    }

    @Test
    @TestTransaction
    void minPlayersGreaterThanMaxPlayersIsRejected() {
        assertRejected(product -> {
            product.minPlayers = 5;
            product.maxPlayers = 4;
        });
    }

    private void assertRejected(java.util.function.Consumer<Product> mutation) {
        Product product = requiredProduct("BGG-US2-INVALID", "invalid");
        mutation.accept(product);

        assertThrows(PersistenceException.class, () -> {
            repository.save(product);
            entityManager.flush();
        });
        entityManager.clear();
    }

    @Test
    @TestTransaction
    void adminPageIncludesInactiveProductsAndSorts() {
        Product alpha = completeProduct("BGG-US5-ADMIN-A", "admin-alpha");
        alpha.name = "Alpha";
        repository.save(alpha);
        Product beta = requiredProduct("BGG-US5-ADMIN-B", "admin-beta");
        beta.name = "Beta";
        beta.price = new BigDecimal("20.00");
        beta.active = false;
        repository.save(beta);
        Product gamma = requiredProduct("BGG-US5-ADMIN-C", "admin-gamma");
        gamma.name = "Gamma";
        gamma.price = new BigDecimal("10.00");
        repository.save(gamma);
        entityManager.flush();
        entityManager.clear();

        PageResult<Product> byName = repository.findAdminPage(0, 20, "name");
        assertEquals(3, byName.totalElements());
        assertEquals(List.of("Alpha", "Beta", "Gamma"), names(byName));
        assertTrue(byName.content().stream().anyMatch(product -> !product.active));
        assertEquals(Set.of("Family", "Strategy"), byName.content().get(0).categories);

        PageResult<Product> byPrice = repository.findAdminPage(0, 20, "price_asc");
        assertEquals(List.of("Gamma", "Beta", "Alpha"), names(byPrice));
    }

    @Test
    @TestTransaction
    void uniquenessChecksExcludeTheCurrentProductOnUpdate() {
        Product first = repository.save(requiredProduct("BGG-US5-UNIQUE-A", "unique-a"));
        Product second = repository.save(requiredProduct("BGG-US5-UNIQUE-B", "unique-b"));
        entityManager.flush();

        assertFalse(repository.existsBySkuAndIdNot("BGG-US5-UNIQUE-A", first.id));
        assertTrue(repository.existsBySkuAndIdNot("BGG-US5-UNIQUE-A", second.id));
        assertFalse(repository.existsBySlugAndIdNot("unique-a", first.id));
        assertTrue(repository.existsBySlugAndIdNot("unique-a", second.id));
    }

    @Test
    @TestTransaction
    void filterQueryMatchesSearchCollectionsAndActiveFlag() {
        repository.save(filterProduct(
                "BGG-US3-CATAN", "catan", "Catan", "Kosmos", "35.00",
                3, 4, 1995, "es", List.of("estrategia", "familia"), List.of("clasico"), true));
        repository.save(filterProduct(
                "BGG-US3-AZUL", "azul", "Azul", "Next Move Games", "30.00",
                2, 4, 2017, "es", List.of("abstracto"), List.of("familiar"), true));
        repository.save(filterProduct(
                "BGG-US3-BRASS", "brass", "Brass", "Roxley", "45.00",
                2, 4, 2018, "en", List.of("estrategia"), List.of("clasico"), true));
        repository.save(filterProduct(
                "BGG-US3-INACTIVE", "catan-legacy", "Catan Legacy", "Kosmos", "35.00",
                3, 4, 1995, "es", List.of("estrategia"), List.of("clasico"), false));
        entityManager.flush();

        PageResult<Product> byName = repository.findActivePage(
                filter("catan", null, null, null, null, null, null, null), 0, 20, "name");
        assertEquals(List.of("Catan"), names(byName));
        assertEquals(1, byName.totalElements());

        PageResult<Product> byPublisher = repository.findActivePage(
                filter("KOSMOS", null, null, null, null, null, null, null), 0, 20, "name");
        assertEquals(List.of("Catan"), names(byPublisher));

        PageResult<Product> byCategory = repository.findActivePage(
                filter(null, "estrategia", null, null, null, null, null, null), 0, 20, "name");
        assertEquals(List.of("Brass", "Catan"), names(byCategory));
        assertEquals(2, byCategory.totalElements());

        PageResult<Product> byTag = repository.findActivePage(
                filter(null, null, "clasico", null, null, null, null, null), 0, 20, "name");
        assertEquals(List.of("Brass", "Catan"), names(byTag));
        assertEquals(2, byTag.totalElements());
    }

    @Test
    @TestTransaction
    void collectionFiltersDoNotDuplicateOrCountInactive() {
        repository.save(filterProduct(
                "BGG-US3-MULTI", "multi", "Multi", "Publisher", "10.00",
                1, 2, 2000, "es", List.of("estrategia", "familia"),
                List.of("clasico", "familiar"), true));
        repository.save(filterProduct(
                "BGG-US3-MULTI-OFF", "multi-off", "Multi Off", "Publisher", "10.00",
                1, 2, 2000, "es", List.of("estrategia", "familia"),
                List.of("clasico", "familiar"), false));
        entityManager.flush();

        PageResult<Product> byCategory = repository.findActivePage(
                filter(null, "estrategia", null, null, null, null, null, null), 0, 20, "name");
        assertEquals(1, byCategory.totalElements());
        assertEquals(List.of("Multi"), names(byCategory));

        PageResult<Product> byTag = repository.findActivePage(
                filter(null, null, "clasico", null, null, null, null, null), 0, 20, "name");
        assertEquals(1, byTag.totalElements());
        assertEquals(List.of("Multi"), names(byTag));
    }

    @Test
    @TestTransaction
    void filterQueryAppliesRangesCombinationAndPagination() {
        repository.save(filterProduct(
                "BGG-US3-R-CATAN", "catan", "Catan", "Kosmos", "35.00",
                3, 4, 1995, "es", List.of("estrategia"), List.of("clasico"), true));
        repository.save(filterProduct(
                "BGG-US3-R-AZUL", "azul", "Azul", "Next Move Games", "30.00",
                2, 4, 2017, "es", List.of("abstracto"), List.of("familiar"), true));
        repository.save(filterProduct(
                "BGG-US3-R-BRASS", "brass", "Brass", "Roxley", "45.00",
                2, 4, 2018, "en", List.of("estrategia"), List.of("clasico"), true));
        repository.save(filterProduct(
                "BGG-US3-R-HAVRE", "le-havre", "Le Havre", "Lookout Games", "40.00",
                1, 5, 2008, "es", List.of("estrategia"), List.of("clasico"), true));
        entityManager.flush();

        PageResult<Product> byPrice = repository.findActivePage(
                filter(null, null, null, null, new BigDecimal("30.00"), new BigDecimal("35.00"), null, null),
                0, 20, "name");
        assertEquals(List.of("Azul", "Catan"), names(byPrice));
        assertEquals(2, byPrice.totalElements());

        PageResult<Product> byPlayers = repository.findActivePage(
                filter(null, null, null, null, null, null, 2, null), 0, 20, "name");
        assertEquals(List.of("Azul", "Brass", "Le Havre"), names(byPlayers));

        PageResult<Product> byUpperPlayerBound = repository.findActivePage(
                filter(null, null, null, null, null, null, 5, null), 0, 20, "name");
        assertEquals(List.of("Le Havre"), names(byUpperPlayerBound));

        PageResult<Product> byLanguageAndYear = repository.findActivePage(
                filter(null, null, null, "es", null, null, null, 1995), 0, 20, "name");
        assertEquals(List.of("Catan"), names(byLanguageAndYear));

        ProductFilter combined = filter(null, "estrategia", "clasico", "es", null, null, null, null);
        PageResult<Product> firstPage = repository.findActivePage(combined, 0, 1, "name");
        assertEquals(List.of("Catan"), names(firstPage));
        assertEquals(2, firstPage.totalElements());
        assertEquals(2, firstPage.totalPages());

        PageResult<Product> secondPage = repository.findActivePage(combined, 1, 1, "name");
        assertEquals(List.of("Le Havre"), names(secondPage));
        assertEquals(2, secondPage.totalElements());
        assertEquals(2, secondPage.totalPages());

        PageResult<Product> byYear = repository.findActivePage(
                filter(null, null, null, null, null, null, null, 2018), 0, 20, "name");
        assertEquals(List.of("Brass"), names(byYear));
    }

    @Test
    @TestTransaction
    void testProfileDoesNotLoadDevSeed() {
        assertEquals(0, Product.count());
    }

    private static ProductFilter filter(
            String q,
            String category,
            String tag,
            String language,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer players,
            Integer year) {
        return new ProductFilter(q, category, tag, language, minPrice, maxPrice, players, year);
    }

    private static List<String> names(PageResult<Product> page) {
        return page.content().stream().map(product -> product.name).toList();
    }

    private static Product filterProduct(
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
        Product product = requiredProduct(sku, slug);
        product.name = name;
        product.publisher = publisher;
        product.price = new BigDecimal(price);
        product.minPlayers = minPlayers;
        product.maxPlayers = maxPlayers;
        product.publicationYear = year;
        product.language = language;
        product.categories = new LinkedHashSet<>(categories);
        product.tags = new LinkedHashSet<>(tags);
        product.active = active;
        return product;
    }

    private static Product completeProduct(String sku, String slug) {
        Product product = requiredProduct(sku, slug);
        product.description = "Trade, build, settle.";
        product.stock = 7;
        product.publisher = "Kosmos";
        product.publicationYear = 1995;
        product.minPlayers = 3;
        product.maxPlayers = 4;
        product.playingTimeMinutes = 60;
        product.language = "Spanish";
        product.categories = new LinkedHashSet<>(List.of(" Strategy ", "Family"));
        product.tags = new LinkedHashSet<>(List.of("classic", "trade"));
        return product;
    }

    private static Product requiredProduct(String sku, String slug) {
        Product product = new Product();
        product.sku = sku;
        product.slug = slug;
        product.name = "Catan";
        product.price = new BigDecimal("34999.00");
        product.weightGrams = 1200;
        return product;
    }
}
