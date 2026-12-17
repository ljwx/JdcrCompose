package com.jdcr.jdcrcompose.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jdcr.jdcrcompose.DemoAppViewModel
import com.jdcr.jdcrcompose.data.Scenario
import com.jdcr.jdcrcompose.navigation.DemoRoute
import com.jdcr.jdcrcompose.ui.component.*

@Composable
internal fun GuideScreen(model: DemoAppViewModel) {
    fun browse(mode: Scenario) {
        model.start(mode)
        model.events.pop(DemoRoute.Home)
    }
    fun open(id: Long) = model.events.navigate(DemoRoute.ProductDetail(id))

    StoreFrame("体验指南", DemoRoute.Guide, actions = {
        TextButton({ browse(Scenario.Browse) }) { Text("恢复浏览") }
    }) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Hint("点一项开始。本机模拟，不影响手机网络。") }
            item { Text("页面状态", style = MaterialTheme.typography.titleMedium) }
            item {
                Group {
                    LinkRow("搜索无结果", "清除筛选，恢复商品") { browse(Scenario.Empty) }
                    HorizontalDivider()
                    LinkRow("断网", "看缓存或重新连接") { browse(Scenario.Offline) }
                    HorizontalDivider()
                    LinkRow("首屏失败", "重新加载第一批商品") { browse(Scenario.FirstFailure) }
                    HorizontalDivider()
                    LinkRow("缺货提醒", "登记后到收藏页查看") { open(3) }
                    HorizontalDivider()
                    LinkRow("商品下架", "查看替代款") { open(4) }
                }
            }
            item { Text("下拉刷新", style = MaterialTheme.typography.titleMedium) }
            item {
                Group {
                    LinkRow("刷新失败", "下拉一次，检查原商品是否保留") { browse(Scenario.RefreshFailure) }
                }
            }
            item { Text("分页加载", style = MaterialTheme.typography.titleMedium) }
            item {
                Group {
                    LinkRow("翻页失败", "滑到底部，只重试下一页") { browse(Scenario.AppendFailure) }
                }
            }
            item { Text("导航与登录", style = MaterialTheme.typography.titleMedium) }
            item {
                Group {
                    LinkRow("通知跳转与登录过期", "打开键盘，模拟过期，重登回到原商品") { open(2) }
                    HorizontalDivider()
                    LinkRow("启动失败", "重试后回到精选") { model.restartWithFailure() }
                }
            }
        }
    }
}
