package ua.kpi.comsys.java;

import ua.kpi.comsys.polyglot.java.JavaProductRepository;
import ua.kpi.comsys.polyglot.java.PricingSummary;
import ua.kpi.comsys.polyglot.kotlin.ProductCatalogOptimizer;
import ua.kpi.comsys.polyglot.kotlin.ProductRepositoryExtensionsKt;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class HybridApp {

    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");

        var repo = new JavaProductRepository();

        String badge = ProductRepositoryExtensionsKt.storeHeader(repo);
        System.out.println("Extension Result: " + badge);

        try (var service = ProductCatalogOptimizer.create(repo)) {
            CompletableFuture<PricingSummary> future = service.calculateBatchValueAsync(List.of(1L, 2L, 3L, 42L, 100L));

            var result = future.join();
            System.out.println("Processed result: " + result);

            try {
                service.calculateBatchValueAsync(List.of(1L, -5L));
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid request rejected: " + e.getMessage());
            }
        }
    }
}
