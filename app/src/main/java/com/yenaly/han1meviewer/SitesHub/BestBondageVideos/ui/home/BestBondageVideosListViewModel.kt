package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.home

import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.model.BestBondageVideosListPage
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.remote.BestBondageVideosRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

sealed interface BestBondageVideosListSource {

    data class Path(val path: String) : BestBondageVideosListSource
    data class Search(val query: String) : BestBondageVideosListSource
}

typealias BestBondageVideosListUiState = SiteListUiState

@HiltViewModel
class BestBondageVideosListViewModel @Inject constructor(
    private val bestBondageVideosRepo: Lazy<BestBondageVideosRepo>,
) : SitePagedListViewModel<BestBondageVideosListSource, BestBondageVideosListPage>() {

    override fun itemsOf(result: BestBondageVideosListPage) = result.items

    override fun hasNextOf(result: BestBondageVideosListPage) = result.hasNext

    override suspend fun fetch(src: BestBondageVideosListSource, page: Int): Result<BestBondageVideosListPage> = when (src) {
        is BestBondageVideosListSource.Path -> bestBondageVideosRepo.get().listing(src.path, page)
        is BestBondageVideosListSource.Search -> bestBondageVideosRepo.get().search(src.query, page)
    }
}
