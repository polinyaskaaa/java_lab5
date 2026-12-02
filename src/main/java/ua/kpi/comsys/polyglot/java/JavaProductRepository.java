package ua.kpi.comsys.polyglot.java;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class JavaProductRepository {

    public static final int MIN_DELAY_MS = 150;
    public static final int MAX_DELAY_MS = 250;

    private final Map<Long, BigDecimal> basePrices;

    public JavaProductRepository() {
        this(Map.of(
                1L, new BigDecimal("1299.99"),
                2L, new BigDecimal("849.50"),
                3L, new BigDecimal("199.00"),
                4L, new BigDecimal("59.90"),
                5L, new BigDecimal("24.99"),
                6L, new BigDecimal("349.00"),
                7L, new BigDecimal("4999.00"),
                8L, new BigDecimal("15.75")));
    }

    public JavaProductRepository(Map<Long, BigDecimal> basePrices) {
        this.basePrices = Map.copyOf(basePrices);
    }

    public @Nullable BigDecimal findBasePrice(long productId) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(MIN_DELAY_MS, MAX_DELAY_MS + 1L));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Price lookup was interrupted", e);
        }
        return basePrices.get(productId);
    }

    public String getStoreLocation() {
        return "KPI-COMSYS-MAIN";
    }
}
