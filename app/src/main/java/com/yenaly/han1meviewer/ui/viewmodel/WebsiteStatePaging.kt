package com.yenaly.han1meviewer.ui.viewmodel

import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.WebsiteState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Lets [PagedListLoader] consume repository flows that emit [WebsiteState]. */
fun <T> Flow<WebsiteState<T>>.asPageState(): Flow<PageState<T>> = map { state ->
    when (state) {
        is WebsiteState.Success -> PageState.Success(state.info)
        is WebsiteState.Error -> PageState.Error(state.throwable)
        WebsiteState.Loading -> PageState.Loading
    }
}
