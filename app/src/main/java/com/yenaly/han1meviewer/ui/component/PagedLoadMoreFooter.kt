package com.yenaly.han1meviewer.ui.component

import androidx.compose.runtime.Composable
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList

/** [LoadMoreFooter] for lists driven by a PagedListLoader. */
@Composable
fun <T> LoadMoreFooter(state: PageState<PagedList<T>>, onRetry: () -> Unit) {
    val success = state as? PageState.Success
    val paged = success?.info
    LoadMoreFooter(
        state = when {
            state is PageState.Error -> PageLoadingState.Error(state.throwable)
            paged != null && !paged.hasMore -> PageLoadingState.NoMoreData
            else -> PageLoadingState.Loading
        },
        loadedPage = paged?.page,
        isLoadingMore = success?.isNextPageLoading == true,
        onRetry = onRetry,
    )
}
