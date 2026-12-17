package com.jdcr.jdcrcompose.ui.screen

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.*
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.*
import com.jdcr.jdcrcompose.DemoAppViewModel
import com.jdcr.jdcrcompose.R
import com.jdcr.jdcrcompose.data.*
import com.jdcr.jdcrcompose.navigation.DemoRoute
import com.jdcr.jdcrcompose.ui.component.*
import com.jdcr.jdcrloadmore.*
import com.jdcr.jdcrmultistate.*
import com.jdcr.jdcrpullrefresh.*
import com.jdcr.navigation.LocalAppNavigator
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first

internal fun productState(refresh: LoadState, itemCount: Int) = when {
    itemCount > 0 -> MultiState.Content
    refresh is LoadState.Loading -> MultiState.Loading
    refresh is LoadState.Error -> if (refresh.error is OfflineException) MultiState.Offline else MultiState.Error
    else -> MultiState.Empty
}

internal fun cacheAction(state: MultiState, open: () -> Unit): ((MultiState) -> Unit)? =
    if (state == MultiState.Offline) ({ open() }) else null

@Composable
internal fun ProductListScreen(model: DemoAppViewModel, loggedIn: Boolean, login: () -> Unit) {
    val navigator = LocalAppNavigator.current
    var list by rememberSaveable { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    StoreFrame("日用精选", DemoRoute.Home, actions = {
        TextButton({ if (loggedIn) confirm = true else login() }) { Text(if (loggedIn) "退出登录" else "登录") }
    }) {
        SearchBar(model.searchText, model.query, model::search)
        key(model.products) {
            val products = model.products.collectAsLazyPagingItems()
            val cached = model.scenario == Scenario.Cached
            val state = productState(products.loadState.refresh, products.itemCount)
            JdcrMultiState(
                state = state,
                modifier = Modifier.fillMaxSize(),
                onRetry = {
                    if (products.loadState.refresh is LoadState.Error) {
                        model.recover()
                        products.retry()
                    } else if (cached && model.query == CatalogQuery()) model.start(Scenario.Browse)
                    else model.search(CatalogQuery())
                },
                onAction = cacheAction(state) { model.start(Scenario.Cached) },
                empty = {
                    val noCache = cached && model.query == CatalogQuery()
                    JdcrStateMessage(if (noCache) "还没有缓存" else "没有找到匹配的商品",
                        Modifier.verticalScroll(rememberScrollState()),
                        detail = if (noCache) "联网后浏览的商品会保留在这里。" else "换个关键词，或清除筛选再看看。") {
                        retry?.let { Primary(if (noCache) "恢复联网" else "清除筛选", onClick = it) }
                        if (cached && !noCache) TextButton({ model.start(Scenario.Browse) }) { Text("恢复联网") }
                    }
                },
            ) {
                CatalogResults(products, model, list, { list = !list }) {
                    navigator.navigate(DemoRoute.ProductDetail(it.id))
                }
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false }, shape = RoundedCornerShape(20.dp),
        title = { Text("退出演示账号？") },
        text = { Text("本次收藏和到货提醒会保留，再次登录即可查看。") },
        confirmButton = { TextButton({ confirm = false; model.logout() }) { Text("退出登录") } },
        dismissButton = { TextButton({ confirm = false }) { Text("取消") } },
    )
}

@Composable
private fun SearchBar(field: TextFieldState, query: CatalogQuery, search: (CatalogQuery) -> Unit) {
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().background(colors.surfaceVariant, RoundedCornerShape(12.dp))
        .padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_search), null, Modifier.size(18.dp), colors.onSurfaceVariant)
        BasicTextField(field,
            Modifier.weight(1f).padding(start = 10.dp).heightIn(min = 48.dp).semantics { contentDescription = "搜索商品" },
            lineLimits = TextFieldLineLimits.SingleLine, textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { focus.clearFocus() },
            decorator = { input ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.text.isEmpty()) Text("搜索商品、品类", color = colors.onSurfaceVariant)
                    input()
                }
            })
        if (query.text.isNotEmpty()) StoreAction(R.drawable.ic_close, "清除搜索") {
            search(query.copy(text = ""))
            focus.clearFocus()
        }
    }
    val categories = remember { listOf("") + ProductCatalog.products.map { it.category }.distinct() }
    val scroll = rememberScrollState()
    LaunchedEffect(query.category) { if (query.category.isEmpty()) scroll.scrollTo(0) }
    Row(Modifier.horizontalScroll(scroll).selectableGroup().padding(horizontal = 6.dp)) {
        categories.forEach { category ->
            val selected = category == query.category
            Box(Modifier.selectable(selected, role = Role.Tab) {
                focus.clearFocus()
                search(query.copy(category = category))
            }.heightIn(min = 48.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                Text(category.ifBlank { "全部" }, style = MaterialTheme.typography.titleSmall,
                    color = if (selected) colors.primary else colors.onSurfaceVariant)
                if (selected) Spacer(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    .size(18.dp, 3.dp).background(colors.primary, RoundedCornerShape(2.dp)))
            }
        }
    }
}

internal val refreshLabels = PullRefreshHeaderLabels("下拉刷新", "松开刷新", "正在更新", "已更新", "更新失败")

@Composable
private fun CatalogResults(
    products: LazyPagingItems<Product>,
    model: DemoAppViewModel,
    list: Boolean,
    switch: () -> Unit,
    open: (Product) -> Unit,
) {
    var interrupted by remember { mutableStateOf(false) }
    val refresh = rememberPullRefreshState(
        onRefresh = {
            interrupted = false
            model.beforeRefresh()
            val result = withTimeoutOrNull(8000) { products.refreshAndAwaitResult() }
            interrupted = result == null
            finish(if (result is LoadState.NotLoading) PullRefreshResult.Success else PullRefreshResult.Failure)
        },
        onRefreshError = { interrupted = true },
        triggerDistance = 68.dp, contentScrollableWhileRefreshing = false, finishDelayMillis = 650,
    )
    val cached = model.scenario == Scenario.Cached
    val failed = products.loadState.refresh is LoadState.Error || interrupted
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val label = when {
                cached -> "仅看已缓存商品"
                failed -> "更新失败，已保留原商品"
                model.scenario == Scenario.RefreshFailure -> "下拉刷新，体验失败恢复"
                model.scenario == Scenario.AppendFailure && products.itemCount <= PRODUCT_PAGE_SIZE -> "向上滑动，体验翻页重试"
                model.query == CatalogQuery() -> "全部好物"
                else -> "筛选结果"
            }
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            if (cached) TextButton({ model.start(Scenario.Browse) }) { Text("恢复联网") }
            else if (failed) TextButton(refresh::refresh) { Text("重试") }
            else StoreAction(R.drawable.ic_refresh, "刷新商品", refresh::refresh)
            StoreAction(if (list) R.drawable.ic_grid else R.drawable.ic_list, if (list) "切到网格" else "切到列表", switch)
        }
        if (cached) ProductFeed(products, list, open)
        else JdcrPullRefresh(refresh, Modifier.fillMaxSize(), header = {
            JdcrClassicHeader(labels = refreshLabels)
        }) { ProductFeed(products, list, open) }
    }
}

@Composable
private fun ProductFeed(products: LazyPagingItems<Product>, list: Boolean, open: (Product) -> Unit) {
    val padding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
    val gap = Arrangement.spacedBy(12.dp)
    if (list) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = padding, verticalArrangement = gap) {
            items(products.itemCount, key = products.itemKey { it.id }) { index ->
                products[index]?.let { ProductRow(it) { open(it) } }
            }
            pagingLoadMoreFooter(products) { Footer() }
        }
    } else {
        LazyVerticalGrid(GridCells.Adaptive(144.dp), Modifier.fillMaxSize(), contentPadding = padding,
            verticalArrangement = gap, horizontalArrangement = gap) {
            items(products.itemCount, key = products.itemKey { it.id },
                span = { GridItemSpan(if (it == 0) maxLineSpan else 1) }) { index ->
                products[index]?.let { product ->
                    if (index == 0) Feature(product) { open(product) }
                    else ProductTile(product) { open(product) }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                JdcrLoadMoreFooter(products.loadMoreUiState(), products::retry) { Footer() }
            }
        }
    }
}

@Composable
private fun LoadMoreFooterScope.Footer() {
    if (error != null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Hint("下一页加载失败")
            TextButton(::retry) { Text("重新加载") }
        }
    } else JdcrClassicLoadMoreFooter(labels = LoadMoreFooterLabels("正在加载", "加载失败", "重试", "已看完全部商品"))
}

/** 在触发刷新前订阅状态，避免遗漏一次很快的 Loading 状态变化。 */
private suspend fun LazyPagingItems<*>.refreshAndAwaitResult(): LoadState = coroutineScope {
    // 先订阅再请求，已有请求只等待，避免重复刷新。
    val result = async(start = CoroutineStart.UNDISPATCHED) {
        snapshotFlow { loadState.refresh }
            .dropWhile { it !is LoadState.Loading }
            .first { it !is LoadState.Loading }
    }
    if (loadState.refresh !is LoadState.Loading) refresh()
    result.await()
}
