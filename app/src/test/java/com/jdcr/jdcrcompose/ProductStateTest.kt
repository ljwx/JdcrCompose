package com.jdcr.jdcrcompose

import androidx.paging.LoadState
import com.jdcr.jdcrcompose.data.OfflineException
import com.jdcr.jdcrcompose.ui.screen.cacheAction
import com.jdcr.jdcrcompose.ui.screen.productState
import com.jdcr.jdcrmultistate.MultiState
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductStateTest {
    private val failed = LoadState.Error(IllegalStateException("demo"))
    private val done = LoadState.NotLoading(endOfPaginationReached = true)

    @Test
    fun noProductsReflectsRefreshResult() {
        assertEquals(MultiState.Loading, productState(LoadState.Loading, 0))
        assertEquals(MultiState.Error, productState(failed, 0))
        assertEquals(MultiState.Empty, productState(done, 0))
    }

    @Test
    fun onlyOfflineOffersASecondAction() {
        val offline = productState(LoadState.Error(OfflineException()), 0)
        assertEquals(MultiState.Offline, offline)
        var opened = 0
        for (state in MultiState.entries) {
            val callback = cacheAction(state) { opened++ }
            assertEquals(state == offline, callback != null)
            callback?.invoke(state)
        }
        assertEquals(1, opened)
    }

    @Test
    fun refreshingAndFailureKeepExistingProductsVisible() {
        for (refresh in listOf(LoadState.Loading, failed, done)) {
            assertEquals(MultiState.Content, productState(refresh, 3))
        }
    }
}
