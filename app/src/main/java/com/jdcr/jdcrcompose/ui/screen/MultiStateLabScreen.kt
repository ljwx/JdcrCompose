package com.jdcr.jdcrcompose.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jdcr.jdcrmultistate.JdcrMultiState
import com.jdcr.jdcrmultistate.JdcrStateMessage
import com.jdcr.jdcrmultistate.MultiState
import com.jdcr.jdcrmultistate.MultiStatePage
import com.jdcr.jdcrmultistate.ProvideMultiStateDefaults

@Composable
internal fun DemoStateDefaults(content: @Composable () -> Unit) {
    ProvideMultiStateDefaults(
        loading = { JdcrStateMessage("正在加载", loading = true) },
        empty = { JdcrStateMessage("暂无内容", detail = "有新内容时会显示在这里") },
        error = {
            JdcrStateMessage("加载失败") {
                retry?.let { Button(it) { Text("重试") } }
            }
        },
        offline = {
            JdcrStateMessage("网络未连接", detail = "请检查网络连接后重试") {
                retry?.let { Button(it) { Text("重新连接") } }
                action?.let { TextButton(it) { Text("查看缓存") } }
            }
        },
        extra = { JdcrStateMessage("即将开放") },
        custom = { JdcrStateMessage("今日已结束") },
        children = content,
    )
}

@Composable
internal fun MultiStateLabScreen(back: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(MultiState.Empty) }
    var localEmpty by rememberSaveable { mutableStateOf(true) }
    var retries by rememberSaveable { mutableIntStateOf(0) }
    var clicks by rememberSaveable { mutableIntStateOf(0) }
    var lastAction by rememberSaveable { mutableStateOf<MultiState?>(null) }

    Scaffold { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TextButton(back) { Text("‹  返回自测") }
            Text("多状态容器", style = MaterialTheme.typography.headlineMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MultiState.entries.forEach { state ->
                    FilterChip(selected == state, { selected = state }, { Text(state.label) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("本页使用搜索空态", Modifier.weight(1f))
                Switch(localEmpty, { localEmpty = it })
            }
            val searchEmpty: MultiStatePage = {
                JdcrStateMessage("没有匹配的商品", detail = "尝试清除筛选条件") {
                    action?.let { Button(it) { Text("清除筛选") } }
                }
            }
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                JdcrMultiState(
                    state = selected,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
                    empty = if (localEmpty) searchEmpty else null,
                    onRetry = {
                        retries++
                        lastAction = null
                        selected = MultiState.Content
                    },
                    onAction = {
                        lastAction = it
                        clicks++
                        selected = MultiState.Content
                    },
                ) {
                    val cached = lastAction == MultiState.Offline
                    JdcrStateMessage(if (cached) "已缓存的商品" else "精选商品", detail = "模拟正文") {
                        TextButton({ selected = MultiState.Empty }) { Text("查看空态") }
                    }
                }
            }
            Text("重试 $retries 次 · 业务操作 $clicks 次")
            Text("在空态切换开关，对比当前页面与应用默认值。切到离线，两种配置均使用全局离线页。重试在本页模拟成功。")
            HorizontalDivider()
            Text("同屏对照", style = MaterialTheme.typography.titleMedium)
            Text("下方始终继承应用默认空态。")
            JdcrMultiState(MultiState.Empty, Modifier.fillMaxWidth())
        }
    }
}

private val MultiState.label: String
    get() = when (this) {
        MultiState.Loading -> "加载中"
        MultiState.Content -> "内容"
        MultiState.Empty -> "空态"
        MultiState.Error -> "错误"
        MultiState.Offline -> "离线"
        MultiState.Extra -> "Extra"
        MultiState.Custom -> "Custom"
    }
