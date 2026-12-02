package ua.kpi.comsys.polyglot.java;

import java.util.List;
import java.util.Objects;

public record ProductBatchQuery(
        List<Long> productIds,
        String categoryFilter
) {
    public ProductBatchQuery {
        Objects.requireNonNull(productIds, "Product IDs list required");
        Objects.requireNonNull(categoryFilter, "Category filter required");
        if (categoryFilter.isBlank()) {
            throw new IllegalArgumentException("Category filter cannot be blank");
        }
        if (productIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Product IDs must be positive");
        }
        productIds = List.copyOf(productIds);
    }
}
