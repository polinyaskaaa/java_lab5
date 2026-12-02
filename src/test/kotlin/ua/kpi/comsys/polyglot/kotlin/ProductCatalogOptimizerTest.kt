package ua.kpi.comsys.polyglot.kotlin

import java.math.BigDecimal
import java.util.concurrent.CompletionException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import ua.kpi.comsys.polyglot.java.JavaProductRepository
import ua.kpi.comsys.polyglot.java.ProductBatchQuery

class ProductCatalogOptimizerTest {

    private val optimizer = ProductCatalogOptimizer(JavaProductRepository())

    @AfterEach
    fun close() = optimizer.close()

    @Test
    @DisplayName("known prices are summed, unknown use the default price")
    fun testSumWithFallback() = runBlocking {
        val query = ProductBatchQuery(listOf(1L, 2L, 3L, 99L), "ELECTRONICS")

        val summary = optimizer.calculateBatchValue(query, BigDecimal("100.00"))

        assertEquals(4, summary.processedCount())
        assertEquals(BigDecimal("2448.49"), summary.totalCatalogValue())
        assertEquals(listOf("ELECTRONICS"), summary.categories())
    }

    @Test
    @DisplayName("all products unknown: count * default price")
    fun testAllUnknown() = runBlocking {
        val summary = optimizer.calculateBatchValue(ProductBatchQuery(listOf(100L, 200L, 300L), "ALL"), BigDecimal.TEN)

        assertEquals(BigDecimal("30"), summary.totalCatalogValue())
    }

    @Test
    @DisplayName("empty batch gives zero")
    fun testEmptyBatch() = runBlocking {
        val summary = optimizer.calculateBatchValue(ProductBatchQuery(emptyList(), "ALL"), BigDecimal.TEN)

        assertEquals(0, summary.processedCount())
        assertEquals(BigDecimal.ZERO, summary.totalCatalogValue())
    }

    @Test
    @Timeout(5)
    @DisplayName("prices are read in parallel: 40 lookups x 150-250 ms take well under 1 s")
    fun testParallel() = runBlocking {
        val ids = (1L..40L).toList()

        val start = System.nanoTime()
        val summary = optimizer.calculateBatchValue(ProductBatchQuery(ids, "ALL"), BigDecimal.ONE)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000

        assertEquals(40, summary.processedCount())
        assertTrue(elapsedMs < 1_000, "took $elapsedMs ms")
    }

    @Test
    @DisplayName("repository calls run on virtual threads")
    fun testVirtualThreads() {
        val threads = ConcurrentHashMap.newKeySet<Thread>()
        val repository = object : JavaProductRepository() {
            override fun findBasePrice(productId: Long): BigDecimal? {
                threads.add(Thread.currentThread())
                return super.findBasePrice(productId)
            }
        }

        ProductCatalogOptimizer(repository).use {
            it.calculateBatchValueAsync(listOf(1L, 2L, 3L, 4L, 5L)).join()
        }

        assertEquals(5, threads.size)
        assertTrue(threads.all { it.isVirtual })
    }

    @Test
    @DisplayName("async facade uses the default price 10")
    fun testAsyncDefault() {
        val summary = optimizer.calculateBatchValueAsync(listOf(8L, 1000L)).join()

        assertEquals(BigDecimal("25.75"), summary.totalCatalogValue())
        assertEquals(listOf(ProductCatalogOptimizer.DEFAULT_CATEGORY), summary.categories())
    }

    @Test
    @DisplayName("async facade validates arguments before starting")
    fun testAsyncValidation() {
        assertThrows(IllegalArgumentException::class.java) {
            optimizer.calculateBatchValueAsync(listOf(1L), BigDecimal("-0.01"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            optimizer.calculateBatchValueAsync(listOf(1L, -2L))
        }
    }

    @Test
    @DisplayName("repository failure completes the future exceptionally")
    fun testRepositoryFailure() {
        val failing = object : JavaProductRepository() {
            override fun findBasePrice(productId: Long): BigDecimal? =
                if (productId == 2L) throw IllegalStateException("database is down") else BigDecimal.ONE
        }

        ProductCatalogOptimizer(failing).use {
            val error = assertThrows(CompletionException::class.java) {
                it.calculateBatchValueAsync(listOf(1L, 2L, 3L)).join()
            }
            assertInstanceOf(IllegalStateException::class.java, error.cause)
        }
    }

    @Test
    @DisplayName("extension function")
    fun testExtension() {
        assertEquals("<< STORE: KPI-COMSYS-MAIN >>", JavaProductRepository().storeHeader())
    }
}
