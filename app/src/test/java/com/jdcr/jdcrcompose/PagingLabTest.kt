package com.jdcr.jdcrcompose

import androidx.paging.PagingSource
import com.jdcr.jdcrcompose.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Test

class PagingLabTest {
    @Test fun faultsAreOneShotAndResettable() = runBlocking {
        val lab = PagingLab()
        val source = ProductPagingSource(ProductCatalog.products, fault = lab, loadDelayMillis = 0)
        val start = PagingSource.LoadParams.Refresh<Int>(null, 5, false)
        val more = PagingSource.LoadParams.Append(5, 5, false)
        lab.failNext(false)
        check(source.load(start) is PagingSource.LoadResult.Error)
        check(source.load(start) is PagingSource.LoadResult.Page)
        lab.failNext(true)
        check(source.load(start) is PagingSource.LoadResult.Page)
        check(source.load(more) is PagingSource.LoadResult.Error)
        check(source.load(more) is PagingSource.LoadResult.Page)
        lab.empty = true
        check((source.load(start) as PagingSource.LoadResult.Page).data.isEmpty())
        lab.reset()
        check((source.load(start) as PagingSource.LoadResult.Page).data.isNotEmpty())
    }
}
