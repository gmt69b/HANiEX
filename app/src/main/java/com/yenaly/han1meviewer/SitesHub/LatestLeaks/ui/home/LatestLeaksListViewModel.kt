package com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.home

import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model.LatestLeaksListPage
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote.LatestLeaksRepo
import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface LatestLeaksListSource {

    data class Path(val path: String) : LatestLeaksListSource
    data class Search(val query: String) : LatestLeaksListSource
}

typealias LatestLeaksListUiState = SiteListUiState

@HiltViewModel
class LatestLeaksListViewModel @Inject constructor(
    private val latestLeaksRepo: Lazy<LatestLeaksRepo>,
) : SitePagedListViewModel<LatestLeaksListSource, LatestLeaksListPage>() {

    override fun itemsOf(result: LatestLeaksListPage) = result.items

    override fun hasNextOf(result: LatestLeaksListPage) = result.hasNext

    override suspend fun fetch(src: LatestLeaksListSource, page: Int): Result<LatestLeaksListPage> = when (src) {
        is LatestLeaksListSource.Path -> latestLeaksRepo.get().listing(src.path, page)
        is LatestLeaksListSource.Search -> latestLeaksRepo.get().search(src.query, page)
    }
}
