package com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.home

import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.model.WumaobiListPage
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.remote.WumaobiRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface WumaobiSource {

    data class Path(val path: String, val sort: String? = null) : WumaobiSource
    data class Search(val query: String) : WumaobiSource
    data class Favorites(val name: String) : WumaobiSource
}

typealias WumaobiListUiState = SiteListUiState

@HiltViewModel
class WumaobiListViewModel @Inject constructor(
    
) : SitePagedListViewModel<WumaobiSource, WumaobiListPage>() {

    override fun itemsOf(result: WumaobiListPage) = result.items

    override fun hasNextOf(result: WumaobiListPage) = result.hasNext

    override suspend fun fetch(src: WumaobiSource, page: Int): Result<WumaobiListPage> = when (src) {
        is WumaobiSource.Path -> WumaobiRepo.listing(src.path, page, src.sort)
        is WumaobiSource.Search -> WumaobiRepo.search(src.query, page)
        is WumaobiSource.Favorites -> WumaobiRepo.favVideos(src.name, page)
    }
}
