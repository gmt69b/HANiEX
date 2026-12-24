package com.yenaly.han1meviewer.SitesHub.JavMost.ui.home

import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostListPage
import com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface JavMostSource {
    data class Listing(val type: String, val group: String) : JavMostSource
    data class Search(val query: String) : JavMostSource
}

typealias JavMostListUiState = SiteListUiState

@HiltViewModel
class JavMostListViewModel @Inject constructor(
    
) : SitePagedListViewModel<JavMostSource, JavMostListPage>() {

    override fun itemsOf(result: JavMostListPage) = result.items

    override fun hasNextOf(result: JavMostListPage) = result.hasNext

    override suspend fun fetch(src: JavMostSource, page: Int): Result<JavMostListPage> = when (src) {
        is JavMostSource.Listing -> JavMostRepo.listing(src.type, src.group, page)
        is JavMostSource.Search -> JavMostRepo.search(src.query, page)
    }
}
