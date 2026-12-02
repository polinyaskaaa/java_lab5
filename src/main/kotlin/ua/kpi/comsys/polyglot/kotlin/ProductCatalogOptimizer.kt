package ua.kpi.comsys.polyglot.kotlin

import java.math.BigDecimal
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.JavaProductRepository
import ua.kpi.comsys.polyglot.java.PricingSummary
import ua.kpi.comsys.polyglot.java.ProductBatchQuery

class ProductCatalogOptimizer(
    private val repository: JavaProductRepository
) : AutoCloseable {

    private val LoomDispatcher = Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + LoomDispatcher)

    suspend fun calculateBatchValue(
        query: ProductBatchQuery,
        defaultPrice: BigDecimal
    ): PricingSummary = coroutineScope {
        val prices: List<BigDecimal> = query.productIds()
            .map { id -> async(LoomDispatcher) { repository.findBasePrice(id) ?: defaultPrice } }
            .awaitAll()

        val sum = prices.sumOf { it }
        PricingSummary(prices.size, sum, listOf(query.categoryFilter()))
    }

    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun calculateBatchValueAsync(
        productIds: List<Long>,
        defaultPrice: BigDecimal = BigDecimal.TEN
    ): CompletableFuture<PricingSummary> {
        require(defaultPrice.signum() >= 0) { "Default price cannot be negative" }
        val query = ProductBatchQuery(productIds, DEFAULT_CATEGORY)
        return scope.future { calculateBatchValue(query, defaultPrice) }
    }

    override fun close() {
        scope.cancel()
        LoomDispatcher.close()
    }

    companion object {
        const val DEFAULT_CATEGORY = "ALL"

        @JvmStatic
        fun create(repository: JavaProductRepository): ProductCatalogOptimizer =
            ProductCatalogOptimizer(repository)
    }
}
