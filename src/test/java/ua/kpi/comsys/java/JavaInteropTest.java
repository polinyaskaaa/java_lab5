package ua.kpi.comsys.java;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.kpi.comsys.polyglot.java.JavaProductRepository;
import ua.kpi.comsys.polyglot.java.PricingSummary;
import ua.kpi.comsys.polyglot.kotlin.ProductCatalogOptimizer;
import ua.kpi.comsys.polyglot.kotlin.ProductRepositoryExtensionsKt;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class JavaInteropTest {

    @Test
    @DisplayName("Kotlin extension is called from Java as a static method of *Kt class")
    void testExtensionFromJava() {
        assertEquals("<< STORE: KPI-COMSYS-MAIN >>",
                ProductRepositoryExtensionsKt.storeHeader(new JavaProductRepository()));
    }

    @Test
    @DisplayName("@JvmStatic factory and const are available without .Companion")
    void testStaticAccess() {
        try (ProductCatalogOptimizer service = ProductCatalogOptimizer.create(new JavaProductRepository())) {
            assertNotNull(service);
        }
        assertEquals("ALL", ProductCatalogOptimizer.DEFAULT_CATEGORY);
    }

    @Test
    @DisplayName("@JvmOverloads: default price 10 is used for unknown products")
    void testDefaultArgument() {
        try (var service = ProductCatalogOptimizer.create(new JavaProductRepository())) {
            CompletableFuture<PricingSummary> future = service.calculateBatchValueAsync(List.of(1L, 42L));
            PricingSummary summary = future.join();

            assertEquals(2, summary.processedCount());
            assertEquals(new BigDecimal("1309.99"), summary.totalCatalogValue());
            assertEquals(List.of("ALL"), summary.categories());
        }
    }

    @Test
    @DisplayName("explicit default price")
    void testExplicitArgument() {
        try (var service = ProductCatalogOptimizer.create(new JavaProductRepository())) {
            PricingSummary summary = service.calculateBatchValueAsync(List.of(42L, 43L), new BigDecimal("2.50")).join();

            assertEquals(new BigDecimal("5.00"), summary.totalCatalogValue());
        }
    }

    @Test
    @DisplayName("@Throws: invalid arguments throw IllegalArgumentException in Java")
    void testExceptions() {
        try (var service = ProductCatalogOptimizer.create(new JavaProductRepository())) {
            assertThrows(IllegalArgumentException.class, () -> service.calculateBatchValueAsync(List.of(0L)));
            assertThrows(IllegalArgumentException.class,
                    () -> service.calculateBatchValueAsync(List.of(1L), new BigDecimal("-1")));
        }
    }

    @Test
    @DisplayName("HybridApp prints the interop results")
    void testHybridApp() {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            HybridApp.main(new String[0]);
        } finally {
            System.setOut(original);
        }
        String output = buffer.toString(StandardCharsets.UTF_8);

        assertTrue(output.contains("Extension Result: << STORE: KPI-COMSYS-MAIN >>"));
        assertTrue(output.contains("processedCount=5, totalCatalogValue=2368.49"));
        assertTrue(output.contains("Invalid request rejected: Product IDs must be positive"));
    }
}
