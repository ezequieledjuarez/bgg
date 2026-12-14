package org.ecommerce.bgg.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.ecommerce.bgg.dto.FieldViolation;
import org.ecommerce.bgg.dto.PageResponse;
import org.ecommerce.bgg.dto.ProductAdminResponse;
import org.ecommerce.bgg.dto.ProductCreateRequest;
import org.ecommerce.bgg.dto.ProductUpdateRequest;
import org.ecommerce.bgg.exception.ApiException;
import org.ecommerce.bgg.mapper.ProductMapper;
import org.ecommerce.bgg.model.Product;
import org.ecommerce.bgg.repository.PageResult;
import org.ecommerce.bgg.repository.ProductRepository;

@ApplicationScoped
public class AdminProductServiceImpl implements AdminProductService {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;
    private static final String DEFAULT_SORT = "name";
    private static final Set<String> SORTS = Set.of("name", "price_asc", "price_desc", "newest");

    private final ProductRepository repository;
    private final ProductMapper mapper;
    private final Validator validator;

    public AdminProductServiceImpl(ProductRepository repository, ProductMapper mapper, Validator validator) {
        this.repository = repository;
        this.mapper = mapper;
        this.validator = validator;
    }

    @Override
    public PageResponse<ProductAdminResponse> list(String pageParam, String sizeParam, String sortParam) {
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
            throw new ApiException(400, "Bad Request", "Invalid admin product parameters", errors);
        }

        PageResult<Product> result = repository.findAdminPage(page, size, sort);
        List<ProductAdminResponse> content = result.content().stream()
                .map(mapper::toAdmin)
                .toList();
        return new PageResponse<>(
                content,
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @Override
    public ProductAdminResponse findById(Long id) {
        return repository.findById(id)
                .map(mapper::toAdmin)
                .orElseThrow(AdminProductServiceImpl::notFound);
    }

    @Override
    @Transactional
    public ProductAdminResponse create(ProductCreateRequest request) {
        List<FieldViolation> errors = validate(request);
        if (!errors.isEmpty()) {
            throw new ApiException(400, "Bad Request", "Invalid product", errors);
        }
        checkDuplicates(request.sku(), request.slug(), null);

        Product product = new Product();
        product.sku = request.sku();
        product.slug = request.slug();
        product.name = request.name();
        product.description = trimToNull(request.description());
        product.price = request.price();
        product.stock = request.stock();
        product.publisher = trimToNull(request.publisher());
        product.publicationYear = request.publicationYear();
        product.minPlayers = request.minPlayers();
        product.maxPlayers = request.maxPlayers();
        product.playingTimeMinutes = request.playingTimeMinutes();
        product.weightGrams = request.weightGrams();
        product.language = trimToNull(request.language());
        product.categories = normalize(request.categories());
        product.tags = normalize(request.tags());
        product.active = request.active() == null || request.active();

        return mapper.toAdmin(repository.save(product));
    }

    @Override
    @Transactional
    public ProductAdminResponse update(Long id, ProductUpdateRequest request) {
        Product product = repository.findById(id).orElseThrow(AdminProductServiceImpl::notFound);
        List<FieldViolation> errors = validate(request);
        if (!errors.isEmpty()) {
            throw new ApiException(400, "Bad Request", "Invalid product", errors);
        }
        checkDuplicates(request.sku(), request.slug(), id);

        product.sku = request.sku();
        product.slug = request.slug();
        product.name = request.name();
        product.description = trimToNull(request.description());
        product.price = request.price();
        product.stock = request.stock();
        product.publisher = trimToNull(request.publisher());
        product.publicationYear = request.publicationYear();
        product.minPlayers = request.minPlayers();
        product.maxPlayers = request.maxPlayers();
        product.playingTimeMinutes = request.playingTimeMinutes();
        product.weightGrams = request.weightGrams();
        product.language = trimToNull(request.language());
        product.categories.clear();
        product.categories.addAll(normalize(request.categories()));
        product.tags.clear();
        product.tags.addAll(normalize(request.tags()));
        product.active = request.active();

        return mapper.toAdmin(repository.save(product));
    }

    @Override
    @Transactional
    public void archive(Long id) {
        Product product = repository.findById(id).orElseThrow(AdminProductServiceImpl::notFound);
        if (!Boolean.TRUE.equals(product.active)) {
            return;
        }
        product.active = false;
        repository.save(product);
    }

    private List<FieldViolation> validate(Object request) {
        List<FieldViolation> errors = new ArrayList<>();
        if (request == null) {
            errors.add(new FieldViolation("body", "must not be null"));
            return errors;
        }
        for (ConstraintViolation<Object> violation : validator.validate(request)) {
            errors.add(new FieldViolation(fieldName(violation), violation.getMessage()));
        }
        if (request instanceof ProductCreateRequest create) {
            validateCrossField(create.minPlayers(), create.maxPlayers(), create.publicationYear(), errors);
        } else if (request instanceof ProductUpdateRequest update) {
            validateCrossField(update.minPlayers(), update.maxPlayers(), update.publicationYear(), errors);
        }
        return errors;
    }

    private static void validateCrossField(
            Integer minPlayers, Integer maxPlayers, Integer publicationYear, List<FieldViolation> errors) {
        if (minPlayers != null && maxPlayers != null && minPlayers > maxPlayers) {
            errors.add(new FieldViolation("maxPlayers", "must be greater than or equal to minPlayers"));
        }
        int maxYear = Year.now().getValue() + 1;
        if (publicationYear != null && publicationYear > maxYear) {
            errors.add(new FieldViolation("publicationYear", "must be at most " + maxYear));
        }
    }

    private void checkDuplicates(String sku, String slug, Long currentId) {
        List<FieldViolation> conflicts = new ArrayList<>();
        boolean skuExists = currentId == null
                ? repository.existsBySku(sku)
                : repository.existsBySkuAndIdNot(sku, currentId);
        boolean slugExists = currentId == null
                ? repository.existsBySlug(slug)
                : repository.existsBySlugAndIdNot(slug, currentId);
        if (skuExists) {
            conflicts.add(new FieldViolation("sku", "already exists"));
        }
        if (slugExists) {
            conflicts.add(new FieldViolation("slug", "already exists"));
        }
        if (!conflicts.isEmpty()) {
            throw new ApiException(409, "Conflict", "Product SKU or slug already exists", conflicts);
        }
    }

    private static String fieldName(ConstraintViolation<Object> violation) {
        String path = violation.getPropertyPath().toString();
        int index = path.indexOf('[');
        return index > 0 ? path.substring(0, index) : path;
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

    private static LinkedHashSet<String> normalize(Set<String> values) {
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        if (values == null) {
            return normalized;
        }
        for (String value : values) {
            if (value == null) {
                continue;
            }
            String trimmed = value.trim();
            if (!trimmed.isEmpty()) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static ApiException notFound() {
        return new ApiException(404, "Not Found", "Product not found", List.of());
    }
}
