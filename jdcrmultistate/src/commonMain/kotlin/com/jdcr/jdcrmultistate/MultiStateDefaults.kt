package com.jdcr.jdcrmultistate

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf

/** 七种状态共用一个插槽契约。 */
typealias MultiStatePage = @Composable MultiStateScope.() -> Unit

/** [retry] 和 [action] 分别绑定当前容器的重试和业务操作。未提供的回调为 null。 */
class MultiStateScope internal constructor(
    val state: MultiState,
    val retry: (() -> Unit)?,
    val action: (() -> Unit)?,
)

@Composable
private fun MultiStateScope.FailureMessage(title: String) {
    JdcrStateMessage(title) {
        retry?.let { Button(onClick = it) { Text("Retry") } }
    }
}

internal data class StatePages(
    val loading: MultiStatePage = { JdcrStateMessage("Loading…", loading = true) },
    val empty: MultiStatePage = { JdcrStateMessage("No content yet") },
    val error: MultiStatePage = { FailureMessage("Unable to load content") },
    val offline: MultiStatePage = { FailureMessage("You’re offline") },
    val extra: MultiStatePage = { JdcrStateMessage("Content unavailable") },
    val custom: MultiStatePage = { JdcrStateMessage("Content unavailable") },
    val content: MultiStatePage = {},
)

internal val LocalStatePages = compositionLocalOf { StatePages() }

/**
 * 为 [children] 内的容器配置默认界面，可在应用根部或任意业务子树使用。
 * 每个未指定的插槽沿用最近的上层配置。操作由使用模板的容器提供。
 */
@Composable
fun ProvideMultiStateDefaults(
    loading: MultiStatePage = LocalStatePages.current.loading,
    empty: MultiStatePage = LocalStatePages.current.empty,
    error: MultiStatePage = LocalStatePages.current.error,
    offline: MultiStatePage = LocalStatePages.current.offline,
    extra: MultiStatePage = LocalStatePages.current.extra,
    custom: MultiStatePage = LocalStatePages.current.custom,
    content: MultiStatePage = LocalStatePages.current.content,
    children: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalStatePages provides StatePages(loading, empty, error, offline, extra, custom, content),
        content = children,
    )
}
