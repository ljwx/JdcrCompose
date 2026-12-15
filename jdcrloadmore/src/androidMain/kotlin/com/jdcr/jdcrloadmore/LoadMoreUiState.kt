package com.jdcr.jdcrloadmore

import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems

/**
 * 将 Paging 3 的追加状态转换为通用 Footer 状态。
 *
 * 该方法不依赖具体 Lazy 容器，可用于 `LazyColumn`、网格、瀑布流或业务自定义布局。
 */
fun LazyPagingItems<*>.loadMoreUiState(
    showEndOfPagination: Boolean = true,
): LoadMoreUiState = mapAppendLoadState(
    appendLoadState = loadState.append,
    itemCount = itemCount,
    showEndOfPagination = showEndOfPagination,
)

internal fun mapAppendLoadState(
    appendLoadState: LoadState,
    itemCount: Int,
    showEndOfPagination: Boolean,
): LoadMoreUiState = when (appendLoadState) {
    LoadState.Loading -> LoadMoreUiState.Loading
    is LoadState.Error -> LoadMoreUiState.Error(appendLoadState.error)
    is LoadState.NotLoading -> {
        if (appendLoadState.endOfPaginationReached &&
            itemCount > 0 &&
            showEndOfPagination
        ) {
            LoadMoreUiState.End
        } else {
            LoadMoreUiState.Idle
        }
    }
}
