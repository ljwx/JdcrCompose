package com.jdcr.jdcrcompose.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.jdcr.jdcrcompose.data.PagingLab
import com.jdcr.jdcrcompose.data.Product

@Composable
internal fun PagingLabScreen(products: LazyPagingItems<Product>, lab: PagingLab, loggedIn: Boolean, back: () -> Unit) {
    var showStates by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf("") }
    if (showStates) {
        BackHandler { showStates = false }
        MultiStateLabScreen { showStates = false }
        return
    }
    fun describe(state: LoadState) = when (state) {
        is LoadState.Error -> "失败 · ${state.error.message}"
        is LoadState.Loading -> "加载中"
        is LoadState.NotLoading -> if (state.endOfPaginationReached) "已到底" else "就绪"
    }
    Scaffold { insets ->
        Column(Modifier.padding(insets).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(back) { Text("‹  返回商品列表") }
            OutlinedButton({ showStates = true }) { Text("多状态容器 · 逐项自测") }
            Text("刷新与分页", style = MaterialTheme.typography.headlineMedium)
            Text("当前 ${products.itemCount} 条 · 刷新${describe(products.loadState.refresh)} · 追加${describe(products.loadState.append)}")
            Text("选择一次故障后返回列表操作。失败只触发一次，重试应恢复。")
            Button({ lab.reset(); lab.failNext(false); back() }) { Text("下一次下拉刷新失败") }
            OutlinedButton({
                lab.reset()
                lab.failNext(true)
                products.refresh()
                back()
            }) { Text("重载后下一次追加失败") }
            OutlinedButton({ lab.reset(); lab.empty = true; products.refresh(); back() }) { Text("查看空列表") }
            OutlinedButton({ lab.reset(); products.refresh(); message = "已恢复本地数据源" }) { Text("还原并刷新") }
            TextButton({ products.retry() }, enabled = products.loadState.hasError) { Text("重试当前失败项") }
            Text(message)
            HorizontalDivider()
            Text("导航与登录", style = MaterialTheme.typography.titleLarge)
            Text(if (loggedIn) "已登录。打开详情后触发登录过期，详情应被拦截。重新登录后核对原商品。" else
                "未登录。进入商品详情应先打开登录页，取消应返回列表。完成登录后应回到对应商品。")
            Text("在详情页旋转屏幕，验证返回栈恢复。退出后再次进入详情，确认受保护内容没有提前展示。")
        }
    }
}
