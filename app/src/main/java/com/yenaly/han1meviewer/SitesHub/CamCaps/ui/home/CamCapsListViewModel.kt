package com.yenaly.han1meviewer.SitesHub.CamCaps.ui.home

import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsListPage
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote.CamCapsRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

sealed interface CamCapsListSource {

    data class Path(val path: String) : CamCapsListSource
    data class Search(val query: String) : CamCapsListSource
}

typealias CamCapsListUiState = SiteListUiState

@HiltViewModel
class CamCapsListViewModel @Inject constructor(
    private val camCapsRepo: Lazy<CamCapsRepo>,
) : SitePagedListViewModel<CamCapsListSource, CamCapsListPage>() {

    override fun itemsOf(result: CamCapsListPage) = result.items

    override fun hasNextOf(result: CamCapsListPage) = result.hasNext

    override suspend fun fetch(src: CamCapsListSource, page: Int): Result<CamCapsListPage> = when (src) {
        is CamCapsListSource.Path -> camCapsRepo.get().listing(src.path, page)
        is CamCapsListSource.Search -> camCapsRepo.get().search(src.query, page)
    }
}
