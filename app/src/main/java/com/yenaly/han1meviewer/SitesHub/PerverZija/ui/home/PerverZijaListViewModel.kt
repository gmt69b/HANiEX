package com.yenaly.han1meviewer.SitesHub.PerverZija.ui.home

import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaListPage
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface PerverZijaSource {

    data class Path(val path: String) : PerverZijaSource
    data class Search(val query: String) : PerverZijaSource
}

typealias PerverZijaListUiState = SiteListUiState

@HiltViewModel
class PerverZijaListViewModel @Inject constructor(
    
) : SitePagedListViewModel<PerverZijaSource, PerverZijaListPage>() {

    override fun itemsOf(result: PerverZijaListPage) = result.items

    override fun hasNextOf(result: PerverZijaListPage) = result.hasNext

    override suspend fun fetch(src: PerverZijaSource, page: Int): Result<PerverZijaListPage> = when (src) {
        is PerverZijaSource.Path -> PerverZijaRepo.listing(src.path, page)
        is PerverZijaSource.Search -> PerverZijaRepo.search(src.query, page)
    }
}
