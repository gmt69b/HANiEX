package com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.home

import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionListPage
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

sealed interface FuckingSessionListSource {

    data class Path(val path: String) : FuckingSessionListSource
    data class Search(val query: String) : FuckingSessionListSource
}

typealias FuckingSessionListUiState = SiteListUiState

@HiltViewModel
class FuckingSessionListViewModel @Inject constructor(
    private val fuckingSessionRepo: Lazy<FuckingSessionRepo>,
) : SitePagedListViewModel<FuckingSessionListSource, FuckingSessionListPage>() {

    override fun itemsOf(result: FuckingSessionListPage) = result.items

    override fun hasNextOf(result: FuckingSessionListPage) = result.hasNext

    override suspend fun fetch(src: FuckingSessionListSource, page: Int): Result<FuckingSessionListPage> = when (src) {
        is FuckingSessionListSource.Path -> fuckingSessionRepo.get().listing(src.path, page)
        is FuckingSessionListSource.Search -> fuckingSessionRepo.get().search(src.query, page)
    }
}
