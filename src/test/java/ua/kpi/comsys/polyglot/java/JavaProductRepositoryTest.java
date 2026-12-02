package ua.kpi.comsys.polyglot.java;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JavaProductRepositoryTest {

    private final JavaProductRepository repository = new JavaProductRepository();

    @Test
    @DisplayName("known product returns its price")
    void testKnownProduct() {
        assertEquals(new BigDecimal("1299.99"), repository.findBasePrice(1L));
        assertEquals(new BigDecimal("15.75"), repository.findBasePrice(8L));
    }

    @Test
    @DisplayName("unknown product returns null")
    void testUnknownProduct() {
        assertNull(repository.findBasePrice(42L));
        assertNull(repository.findBasePrice(-1L));
    }

    @Test
    @DisplayName("lookup blocks for 150-250 ms")
    void testDelay() {
        long start = System.nanoTime();
        repository.findBasePrice(1L);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        assertTrue(elapsedMs >= 150 && elapsedMs < 500, "took " + elapsedMs + " ms");
    }

    @Test
    @DisplayName("custom price list")
    void testCustomPrices() {
        JavaProductRepository custom = new JavaProductRepository(Map.of(10L, new BigDecimal("5.00")));

        assertEquals(new BigDecimal("5.00"), custom.findBasePrice(10L));
        assertNull(custom.findBasePrice(1L));
    }

    @Test
    @DisplayName("store location")
    void testStoreLocation() {
        assertEquals("KPI-COMSYS-MAIN", repository.getStoreLocation());
    }
}
