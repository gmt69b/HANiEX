package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home

import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderListPage
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderRepo
import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface PornHoarderListSource {

    data class Path(val path: String) : PornHoarderListSource
    data class Search(val query: String) : PornHoarderListSource
}

typealias PornHoarderListUiState = SiteListUiState

@HiltViewModel
class PornHoarderListViewModel @Inject constructor(
    private val pornHoarderRepo: Lazy<PornHoarderRepo>,
) : SitePagedListViewModel<PornHoarderListSource, PornHoarderListPage>() {

    override fun itemsOf(result: PornHoarderListPage) = result.items

    override fun hasNextOf(result: PornHoarderListPage) = result.hasNext

    override suspend fun fetch(src: PornHoarderListSource, page: Int): Result<PornHoarderListPage> = when (src) {
        is PornHoarderListSource.Path -> pornHoarderRepo.get().listing(src.path, page)
        is PornHoarderListSource.Search -> pornHoarderRepo.get().search(src.query, page)
    }
}
