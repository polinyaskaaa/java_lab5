package ua.kpi.comsys.polyglot.java;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RecordsTest {

    @Test
    @DisplayName("ProductBatchQuery: valid query keeps the data")
    void testValidQuery() {
        ProductBatchQuery query = new ProductBatchQuery(List.of(1L, 2L), "ELECTRONICS");

        assertEquals(List.of(1L, 2L), query.productIds());
        assertEquals("ELECTRONICS", query.categoryFilter());
    }

    @Test
    @DisplayName("ProductBatchQuery: null arguments throw NullPointerException")
    void testQueryNulls() {
        Exception ids = assertThrows(NullPointerException.class, () -> new ProductBatchQuery(null, "ALL"));
        assertEquals("Product IDs list required", ids.getMessage());

        Exception category = assertThrows(NullPointerException.class, () -> new ProductBatchQuery(List.of(1L), null));
        assertEquals("Category filter required", category.getMessage());
    }

    @Test
    @DisplayName("ProductBatchQuery: blank category and bad IDs throw IllegalArgumentException")
    void testQueryInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new ProductBatchQuery(List.of(1L), " "));
        assertThrows(IllegalArgumentException.class, () -> new ProductBatchQuery(List.of(1L, 0L), "ALL"));
        assertThrows(IllegalArgumentException.class, () -> new ProductBatchQuery(List.of(-3L), "ALL"));
        assertThrows(IllegalArgumentException.class,
                () -> new ProductBatchQuery(Arrays.asList(1L, null), "ALL"));
    }

    @Test
    @DisplayName("ProductBatchQuery: list is copied and immutable")
    void testQueryImmutable() {
        List<Long> source = new ArrayList<>(List.of(1L, 2L));
        ProductBatchQuery query = new ProductBatchQuery(source, "ALL");
        source.add(3L);

        assertEquals(2, query.productIds().size());
        assertThrows(UnsupportedOperationException.class, () -> query.productIds().add(4L));
    }

    @Test
    @DisplayName("ProductBatchQuery: empty list is allowed")
    void testQueryEmpty() {
        assertTrue(new ProductBatchQuery(List.of(), "ALL").productIds().isEmpty());
    }

    @Test
    @DisplayName("PricingSummary: validation")
    void testSummaryValidation() {
        assertThrows(NullPointerException.class, () -> new PricingSummary(1, null, List.of()));
        assertThrows(NullPointerException.class, () -> new PricingSummary(1, BigDecimal.ONE, null));
        assertThrows(IllegalArgumentException.class, () -> new PricingSummary(-1, BigDecimal.ONE, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new PricingSummary(1, new BigDecimal("-0.01"), List.of()));
    }

    @Test
    @DisplayName("PricingSummary: categories are copied")
    void testSummaryCategories() {
        List<String> categories = new ArrayList<>(List.of("ALL"));
        PricingSummary summary = new PricingSummary(2, new BigDecimal("20"), categories);
        categories.add("OTHER");

        assertEquals(List.of("ALL"), summary.categories());
        assertThrows(UnsupportedOperationException.class, () -> summary.categories().add("X"));
    }
}
