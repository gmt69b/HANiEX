package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.home

import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDListPage
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDRepo
import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface XXXParodyHDListSource {

    data class Path(val path: String) : XXXParodyHDListSource
    data class Search(val query: String) : XXXParodyHDListSource
}

typealias XXXParodyHDListUiState = SiteListUiState

@HiltViewModel
class XXXParodyHDListViewModel @Inject constructor(
    private val xxxParodyHdRepo: Lazy<XXXParodyHDRepo>,
) : SitePagedListViewModel<XXXParodyHDListSource, XXXParodyHDListPage>() {

    override fun itemsOf(result: XXXParodyHDListPage) = result.items

    override fun hasNextOf(result: XXXParodyHDListPage) = result.hasNext

    override suspend fun fetch(src: XXXParodyHDListSource, page: Int): Result<XXXParodyHDListPage> = when (src) {
        is XXXParodyHDListSource.Path -> xxxParodyHdRepo.get().listing(src.path, page)
        is XXXParodyHDListSource.Search -> xxxParodyHdRepo.get().search(src.query, page)
    }
}
