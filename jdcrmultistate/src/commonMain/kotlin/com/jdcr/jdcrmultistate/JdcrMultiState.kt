package com.jdcr.jdcrmultistate

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * 只组合 [state] 对应的插槽。请求、重试和状态切换均由调用方驱动。
 *
 * 省略或传 null 的插槽继承 [ProvideMultiStateDefaults]。本次传入的插槽只影响当前容器。
 * 默认错误和离线页在提供 [onRetry] 时显示重试按钮。
 * 模板可按需使用 [MultiStateScope.retry] 和 [MultiStateScope.action]。
 * [onAction] 接收操作所属状态，两个回调互不触发。
 * 默认按内容测量。用 [modifier] 指定整页或局部区域，子项可自行填满可用空间。
 * 切换时原插槽离开组合。跨状态保留的列表位置、表单等应提升到容器外。
 * 同一可组合函数可以用于多个插槽，各自的 remember 和副作用按状态隔离。
 */
@Composable
fun JdcrMultiState(
    state: MultiState,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    onAction: ((MultiState) -> Unit)? = null,
    loading: MultiStatePage? = null,
    empty: MultiStatePage? = null,
    error: MultiStatePage? = null,
    offline: MultiStatePage? = null,
    extra: MultiStatePage? = null,
    custom: MultiStatePage? = null,
    content: MultiStatePage? = null,
) {
    val defaults = LocalStatePages.current
    val page = when (state) {
        MultiState.Loading -> loading ?: defaults.loading
        MultiState.Content -> content ?: defaults.content
        MultiState.Empty -> empty ?: defaults.empty
        MultiState.Error -> error ?: defaults.error
        MultiState.Offline -> offline ?: defaults.offline
        MultiState.Extra -> extra ?: defaults.extra
        MultiState.Custom -> custom ?: defaults.custom
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        key(state) {
            val scope = remember(state, onRetry, onAction) {
                MultiStateScope(
                    state = state,
                    retry = onRetry,
                    action = onAction?.let { callback -> { callback(state) } },
                )
            }
            scope.page()
        }
    }
}
