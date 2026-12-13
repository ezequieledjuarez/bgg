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
    void testProfileDoesNotLoadDevSeed() {
        assertEquals(0, Product.count());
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
