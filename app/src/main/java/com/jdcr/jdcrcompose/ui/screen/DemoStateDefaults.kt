package com.jdcr.jdcrcompose.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jdcr.jdcrcompose.ui.component.Primary
import com.jdcr.jdcrmultistate.*

@Composable
internal fun DemoStateDefaults(content: @Composable () -> Unit) {
    ProvideMultiStateDefaults(
        loading = { JdcrStateMessage("正在加载商品", loading = true) },
        empty = { Notice("还没有收藏", "打开喜欢的商品，点「加入收藏」，就能在这里找到它。", "去逛逛") },
        error = { Notice("商品暂时加载不了", "商品服务刚才没有响应，请再试一次。", "重新加载") },
        offline = { Notice("网络已断开", "可以重新连接，或先看本次已加载的商品。", "重新连接", "查看缓存") },
        children = content,
    )
}

@Composable
internal fun MultiStateScope.Notice(title: String, hint: String, primary: String, secondary: String? = null) {
    JdcrStateMessage(title, Modifier.verticalScroll(rememberScrollState()), detail = hint) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 8.dp)) {
            (retry ?: action)?.let { Primary(primary, onClick = it) }
            if (secondary != null && retry != null) action?.let { TextButton(it) { Text(secondary) } }
        }
    }
}
