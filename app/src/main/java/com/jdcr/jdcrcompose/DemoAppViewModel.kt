package com.jdcr.jdcrcompose

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.*
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import com.jdcr.jdcrcompose.auth.DemoAuthService
import com.jdcr.jdcrcompose.data.*
import com.jdcr.jdcrcompose.navigation.DemoRoute
import com.jdcr.jdcrcompose.navigation.DemoSplashInitializer
import com.jdcr.navigation.command.ExternalNavigationDispatcher
import com.jdcr.navigation.common.CommonRoute
import kotlinx.coroutines.*

internal class DemoAppViewModel : ViewModel() {
    val authService = DemoAuthService()
    val splashInitializer = DemoSplashInitializer()
    val events = ExternalNavigationDispatcher()
    var saved by mutableStateOf(emptySet<Long>())
        private set
    var reminders by mutableStateOf(emptySet<Long>())
        private set
    var scenario by mutableStateOf(Scenario.Browse)
        private set
    val searchText = TextFieldState()
    var query by mutableStateOf(CatalogQuery())
        private set

    private val cache = linkedMapOf<Long, Product>()
    private class Request(val query: CatalogQuery, val scenario: Scenario) {
        val network = PagingLab().apply {
            when (scenario) {
                Scenario.FirstFailure -> failNext(false)
                Scenario.AppendFailure -> failNext(true)
                Scenario.Offline -> offline = true
                else -> Unit
            }
        }
    }
    private var request = Request(query, scenario)
    private var pagingScope = newPagingScope()
    var products by mutableStateOf(loadProducts(request))
        private set

    // 同一查询返回时复用翻页位置。换查询时同时丢弃旧快照和它的分页任务。
    private fun newPagingScope() = CoroutineScope(
        viewModelScope.coroutineContext + SupervisorJob(viewModelScope.coroutineContext.job)
    )

    private fun reload() {
        if (searchText.text.toString() != query.text) searchText.setTextAndPlaceCursorAtEnd(query.text)
        pagingScope.cancel()
        pagingScope = newPagingScope()
        request = Request(query, scenario)
        products = loadProducts(request)
    }

    private fun loadProducts(request: Request): Flow<PagingData<Product>> {
        val cached = request.scenario == Scenario.Cached
        val catalog = if (cached) synchronized(cache) { cache.values.toList() } else ProductCatalog.products
        val matches = catalog.filter(request.query::matches)
        return Pager(PagingConfig(PRODUCT_PAGE_SIZE, prefetchDistance = 1, enablePlaceholders = false,
            initialLoadSize = PRODUCT_PAGE_SIZE)) {
            ProductPagingSource(matches, fault = request.network, loadDelayMillis = if (cached) 0 else 550) { page ->
                if (!cached) synchronized(cache) { page.forEach { cache[it.id] = it } }
            }
        }.flow.cachedIn(pagingScope)
    }

    init {
        viewModelScope.launch { authService.restoreSession() }
        viewModelScope.launch {
            snapshotFlow { searchText.text.toString() }.collect { search(query.copy(text = it)) }
        }
    }

    fun search(value: CatalogQuery) {
        if (value == query) return
        query = value
        if (scenario != Scenario.Cached && scenario != Scenario.Offline) scenario = Scenario.Browse
        reload()
    }

    fun start(mode: Scenario) {
        scenario = mode
        query = if (mode == Scenario.Empty) CatalogQuery("投影仪") else CatalogQuery()
        reload()
    }

    fun beforeRefresh() {
        if (scenario == Scenario.RefreshFailure) {
            request.network.failNext(false)
            scenario = Scenario.Browse
        }
    }

    fun recover() {
        request.network.offline = false
        scenario = Scenario.Browse
    }

    var stockReport by mutableStateOf<String?>(null)
        private set

    suspend fun checkStock() {
        delay(650)
        val products = (saved + reminders).mapNotNull(ProductCatalog::find)
        val missing = products.filter { it.availability == Availability.SoldOut }
        val now = java.text.DateFormat.getTimeInstance().format(java.util.Date())
        stockReport = if (missing.isEmpty()) "$now  ·  ${products.size} 件商品均有货"
            else "$now  ·  ${missing.joinToString { it.name }} 仍缺货，提醒已保留"
    }

    fun toggleSaved(id: Long) { saved = saved.toggle(id); stockReport = null }
    fun toggleReminder(id: Long) { reminders = reminders.toggle(id); stockReport = null }

    fun logout() {
        viewModelScope.launch {
            authService.logout()
            events.reset(DemoRoute.Home)
        }
    }

    fun restartWithFailure() {
        splashInitializer.failNext()
        events.reset(CommonRoute.Splash)
    }
}
