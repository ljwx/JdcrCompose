package com.jdcr.jdcrcompose.ui.screen

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jdcr.jdcrcompose.DemoAppViewModel
import com.jdcr.jdcrcompose.data.*
import com.jdcr.jdcrcompose.navigation.DemoRoute
import com.jdcr.jdcrcompose.ui.component.*
import com.jdcr.jdcrmultistate.*
import com.jdcr.jdcrpullrefresh.*
import com.jdcr.navigation.LocalAppNavigator

@Composable
internal fun ProductDetailScreen(product: Product?, model: DemoAppViewModel) {
    val nav = LocalAppNavigator.current
    StoreFrame("商品详情", back = model.events::back) {
        if (product == null) {
            JdcrStateMessage("商品不存在") { Primary("返回精选") { nav.popTo(DemoRoute.Home) } }
            return@StoreFrame
        }
        val saved = product.id in model.saved
        val subscribed = product.id in model.reminders
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Artwork(product, Modifier.fillMaxWidth().heightIn(max = 300.dp).aspectRatio(1.28f)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)).padding(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(product.name, style = MaterialTheme.typography.headlineMedium)
                Hint("${product.category}   ·   ★ ${product.rating}   ·   ${product.summary}")
                Text(product.price, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
            Text(product.description)
            if (product.id == 2L) {
                TextButton(model.authService::expireSession) { Text("模拟登录过期") }
            }
        }
        val state = when (product.availability) {
            Availability.Available -> MultiState.Content
            Availability.SoldOut -> MultiState.Extra
            Availability.Ended -> MultiState.Custom
        }
        Surface(Modifier.fillMaxWidth()) {
            JdcrMultiState(
                state = state,
                onAction = { when (it) {
                    MultiState.Extra -> model.toggleReminder(product.id)
                    MultiState.Custom -> model.events.replace(DemoRoute.ProductDetail(13L))
                    MultiState.Content -> model.toggleSaved(product.id)
                    else -> Unit
                } },
                extra = {
                    Notice(if (subscribed) "已登记到货提醒" else "暂时缺货",
                        if (subscribed) "到「收藏」下拉检查库存。" else "登记后可以在「收藏」里跟踪库存。",
                        if (subscribed) "取消提醒" else "到货提醒")
                },
                custom = { Notice("这款收纳包已下架", "出行系列还有一款轻便颈枕。", "看看旅行颈枕") },
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (saved) Hint("已加入收藏，可以在「收藏」中查看", Modifier.padding(bottom = 8.dp))
                    action?.let { Primary(if (saved) "移出收藏" else "加入收藏", Modifier.fillMaxWidth(), onClick = it) }
                }
            }
        }
    }
}

@Composable
internal fun SavedScreen(model: DemoAppViewModel) {
    val nav = LocalAppNavigator.current
    val items = (model.reminders + model.saved).mapNotNull(ProductCatalog::find)
    StoreFrame("我的收藏", DemoRoute.Saved) {
        JdcrMultiState(
            if (items.isEmpty()) MultiState.Empty else MultiState.Content, Modifier.fillMaxSize(),
            onRetry = { nav.popTo(DemoRoute.Home) },
        ) {
            JdcrPullRefresh(
                onRefresh = { model.checkStock(); PullRefreshResult.Success },
                header = { JdcrClassicHeader(labels = refreshLabels) },
            ) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { Hint("共 ${items.size} 件   ·   下拉检查库存") }
                    model.stockReport?.let { message -> item { Hint(message) } }
                    items(items, key = { it.id }) { product ->
                        if (product.id in model.reminders) Hint("已登记到货提醒", Modifier.padding(bottom = 6.dp))
                        ProductRow(product) { nav.navigate(DemoRoute.ProductDetail(product.id)) }
                    }
                }
            }
        }
    }
}
