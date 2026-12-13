package org.ecommerce.bgg.service;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.ecommerce.bgg.dto.FieldViolation;
import org.ecommerce.bgg.dto.PageResponse;
import org.ecommerce.bgg.dto.ProductSummaryResponse;
import org.ecommerce.bgg.exception.ApiException;
import org.ecommerce.bgg.mapper.ProductMapper;
import org.ecommerce.bgg.model.Product;
import org.ecommerce.bgg.repository.PageResult;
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
    public PageResponse<ProductSummaryResponse> browse(String pageParam, String sizeParam, String sortParam) {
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
        if (!errors.isEmpty()) {
            throw new ApiException(400, "Bad Request", "Invalid browse parameters", errors);
        }

        PageResult<Product> result = repository.findActivePage(page, size, sort);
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
}
