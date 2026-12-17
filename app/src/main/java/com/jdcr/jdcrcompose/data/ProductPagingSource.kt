package com.jdcr.jdcrcompose.data

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.delay

internal const val PRODUCT_PAGE_SIZE = 5

/** 示例商品的内存分页数据源，实际项目中通常替换为接口或数据库实现。 */
internal class ProductPagingSource(
    private val products: List<Product>,
    private val pageSize: Int = PRODUCT_PAGE_SIZE,
    private val fault: PagingLab = PagingLab(),
    private val loadDelayMillis: Long = 600L,
    private val onLoaded: (List<Product>) -> Unit = {},
) : PagingSource<Int, Product>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Product> {
        if (loadDelayMillis > 0) delay(loadDelayMillis)

        if (fault.offline) return LoadResult.Error(OfflineException())
        if (fault.consume(params is LoadParams.Append)) {
            return LoadResult.Error(IllegalStateException("商品服务暂时不可用"))
        }
        if (fault.empty) return LoadResult.Page(emptyList(), null, null)
        val startIndex = params.key ?: 0
        if (startIndex >= products.size) {
            return LoadResult.Page(
                data = emptyList(),
                prevKey = if (startIndex == 0) {
                    null
                } else {
                    (startIndex - params.loadSize).coerceAtLeast(0)
                },
                nextKey = null,
            )
        }

        val endIndex = (startIndex + params.loadSize).coerceAtMost(products.size)
        val page = products.subList(startIndex, endIndex)
        onLoaded(page)
        return LoadResult.Page(
            data = page,
            prevKey = if (startIndex == 0) {
                null
            } else {
                (startIndex - params.loadSize).coerceAtLeast(0)
            },
            nextKey = endIndex.takeIf { it < products.size },
        )
    }

    override fun getRefreshKey(state: PagingState<Int, Product>): Int? {
        val anchorPosition = state.anchorPosition ?: return null
        val anchorPage = state.closestPageToPosition(anchorPosition) ?: return null
        return anchorPage.prevKey?.plus(pageSize) ?: anchorPage.nextKey?.minus(pageSize)
    }
}


internal class PagingLab {
    @Volatile var offline = false
    @Volatile var empty = false
    private val failure = java.util.concurrent.atomic.AtomicReference<Failure?>(null)
    private enum class Failure { Append, Refresh }
    private fun target(append: Boolean) = if (append) Failure.Append else Failure.Refresh
    fun failNext(append: Boolean) { failure.set(target(append)) }
    fun consume(append: Boolean) = failure.compareAndSet(target(append), null)
    fun reset() {
        offline = false
        empty = false
        failure.set(null)
    }
}
