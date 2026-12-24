package com.yenaly.han1meviewer.SitesHub.FullVideos.ui.home

import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.model.FullVideosListPage
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote.FullVideosRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

sealed interface FullVideosSource {

    data class Path(val path: String) : FullVideosSource
    data class Search(val query: String) : FullVideosSource
}

typealias FullVideosListUiState = SiteListUiState

@HiltViewModel
class FullVideosListViewModel @Inject constructor(
    private val fullVideosRepo: Lazy<FullVideosRepo>,
) : SitePagedListViewModel<FullVideosSource, FullVideosListPage>() {

    override fun itemsOf(result: FullVideosListPage) = result.items

    override fun hasNextOf(result: FullVideosListPage) = result.hasNext

    override suspend fun fetch(src: FullVideosSource, page: Int): Result<FullVideosListPage> = when (src) {
        is FullVideosSource.Path -> fullVideosRepo.get().listing(src.path, page)
        is FullVideosSource.Search -> fullVideosRepo.get().search(src.query, page)
    }
}
