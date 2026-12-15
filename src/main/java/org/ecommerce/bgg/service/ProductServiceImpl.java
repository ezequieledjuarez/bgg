package org.ecommerce.bgg.service;

import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.ecommerce.bgg.dto.FieldViolation;
import org.ecommerce.bgg.dto.PageResponse;
import org.ecommerce.bgg.dto.ProductDetailResponse;
import org.ecommerce.bgg.dto.ProductSummaryResponse;
import org.ecommerce.bgg.exception.ApiException;
import org.ecommerce.bgg.mapper.ProductMapper;
import org.ecommerce.bgg.model.Product;
import org.ecommerce.bgg.repository.PageResult;
import org.ecommerce.bgg.repository.ProductFilter;
import org.ecommerce.bgg.repository.ProductRepository;

@ApplicationScoped
public class ProductServiceImpl implements ProductService {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;
    private static final String DEFAULT_SORT = "name";
    private static final Set<String> SORTS = Set.of("name", "price_asc", "price_desc", "newest");

    private final ProductRepository repository;
    private final ProductMapper mapper;

    public ProductServiceImpl(ProductRepository repository, ProductMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public ProductDetailResponse findPublicBySlug(String slug) {
        return repository.findActiveBySlug(slug)
                .map(mapper::toDetail)
                .orElseThrow(() -> new ApiException(404, "Not Found", "Product not found", List.of()));
    }

    @Override
    public PageResponse<ProductSummaryResponse> browse(
            String pageParam,
            String sizeParam,
            String sortParam,
            String qParam,
            String categoryParam,
            String tagParam,
            String languageParam,
            String minPriceParam,
            String maxPriceParam,
            String playersParam,
            String yearParam) {
        List<FieldViolation> errors = new ArrayList<>();
        int page = parseInt(pageParam, "page", DEFAULT_PAGE, errors);
        int size = parseInt(sizeParam, "size", DEFAULT_SIZE, errors);
        String sort = (sortParam == null || sortParam.isBlank()) ? DEFAULT_SORT : sortParam;

        if (page < 0) {
            errors.add(new FieldViolation("page", "must be greater than or equal to 0"));
        }
        if (size < 1 || size > MAX_SIZE) {
            errors.add(new FieldViolation("size", "must be between 1 and 100"));
        }
        if (!SORTS.contains(sort)) {
            errors.add(new FieldViolation("sort", "must be one of name, price_asc, price_desc, newest"));
        }

        String q = parseText(qParam, "q", 200, errors);
        String category = parseText(categoryParam, "category", 80, errors);
        String tag = parseText(tagParam, "tag", 60, errors);
        String language = parseText(languageParam, "language", 40, errors);

        BigDecimal minPrice = parseDecimal(minPriceParam, "minPrice", errors);
        BigDecimal maxPrice = parseDecimal(maxPriceParam, "maxPrice", errors);
        if (minPrice != null && minPrice.signum() < 0) {
            errors.add(new FieldViolation("minPrice", "must be greater than or equal to 0"));
        }
        if (maxPrice != null && maxPrice.signum() < 0) {
            errors.add(new FieldViolation("maxPrice", "must be greater than or equal to 0"));
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            errors.add(new FieldViolation("maxPrice", "must be greater than or equal to minPrice"));
        }

        Integer players = parseOptionalInt(playersParam, "players", errors);
        if (players != null && players < 1) {
            errors.add(new FieldViolation("players", "must be greater than or equal to 1"));
        }

        Integer year = parseOptionalInt(yearParam, "year", errors);
        int maxYear = Year.now().getValue() + 1;
        if (year != null && (year < 1000 || year > maxYear)) {
            errors.add(new FieldViolation("year", "must be between 1000 and " + maxYear));
        }

        if (!errors.isEmpty()) {
            throw new ApiException(400, "Bad Request", "Invalid browse parameters", errors);
        }

        ProductFilter filter = new ProductFilter(q, category, tag, language, minPrice, maxPrice, players, year);
        PageResult<Product> result = repository.findActivePage(filter, page, size, sort);
        List<ProductSummaryResponse> content = result.content().stream()
                .map(mapper::toSummary)
                .toList();
        return new PageResponse<>(
                content,
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    private static int parseInt(String raw, String field, int fallback, List<FieldViolation> errors) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException exception) {
            errors.add(new FieldViolation(field, "must be an integer"));
            return fallback;
        }
    }

    private static Integer parseOptionalInt(String raw, String field, List<FieldViolation> errors) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException exception) {
            errors.add(new FieldViolation(field, "must be an integer"));
            return null;
        }
    }

    private static BigDecimal parseDecimal(String raw, String field, List<FieldViolation> errors) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException exception) {
            errors.add(new FieldViolation(field, "must be a number"));
            return null;
        }
    }

    private static String parseText(String raw, String field, int maxLength, List<FieldViolation> errors) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.isEmpty()) {
            return null;
        }
        if (value.length() > maxLength) {
            errors.add(new FieldViolation(field, "must be at most " + maxLength + " characters"));
            return null;
        }
        return value;
    }
}
