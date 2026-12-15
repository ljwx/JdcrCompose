package com.jdcr.jdcrloadmore

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems

/**
 * 在 `LazyColumn` 末尾添加 Paging 3 加载更多 Footer。
 *
 * 该扩展只读取 [LazyPagingItems.loadState]，不会维护页码、发起业务请求或注册滚动监听。
 * [key] 必须在同一个列表中保持唯一；使用字符串类型可以确保它能被 Android Bundle 保存。
 */
fun LazyListScope.pagingLoadMoreFooter(
    pagingItems: LazyPagingItems<*>,
    key: String = DEFAULT_LOAD_MORE_FOOTER_KEY,
    modifier: Modifier = Modifier,
    showEndOfPagination: Boolean = true,
    footer: @Composable LoadMoreFooterScope.() -> Unit = {
        JdcrClassicLoadMoreFooter()
    },
) {
    item(
        key = key,
        contentType = LoadMoreFooterContentType,
    ) {
        val state = pagingItems.loadMoreUiState(showEndOfPagination)
        JdcrLoadMoreFooter(
            state = state,
            onRetry = pagingItems::retry,
            modifier = modifier,
            footer = footer,
        )
    }
}

private const val DEFAULT_LOAD_MORE_FOOTER_KEY = "com.jdcr.jdcrloadmore.footer"

private object LoadMoreFooterContentType
