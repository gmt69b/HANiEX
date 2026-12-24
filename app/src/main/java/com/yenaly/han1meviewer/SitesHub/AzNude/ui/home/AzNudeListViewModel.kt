package com.yenaly.han1meviewer.SitesHub.AzNude.ui.home

import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeListPage
import com.yenaly.han1meviewer.SitesHub.AzNude.data.remote.AzNudeRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

sealed interface AzNudeListSource {

    data class Path(val path: String) : AzNudeListSource
    data class Search(val query: String) : AzNudeListSource
}

typealias AzNudeListUiState = SiteListUiState

@HiltViewModel
class AzNudeListViewModel @Inject constructor(
    private val azNudeRepo: Lazy<AzNudeRepo>,
) : SitePagedListViewModel<AzNudeListSource, AzNudeListPage>() {

    override fun itemsOf(result: AzNudeListPage) = result.items

    override fun hasNextOf(result: AzNudeListPage) = result.hasNext

    override suspend fun fetch(src: AzNudeListSource, page: Int): Result<AzNudeListPage> = when (src) {
        is AzNudeListSource.Path -> azNudeRepo.get().listing(src.path, page)
        is AzNudeListSource.Search -> azNudeRepo.get().search(src.query, page)
    }
}
