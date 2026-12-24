package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.home

import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruListPage
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

sealed interface JavGuruSource {
    data class Listing(val path: String, val sort: String = "") : JavGuruSource
    data class Search(val query: String) : JavGuruSource
}

typealias JavGuruListUiState = SiteListUiState

@HiltViewModel
class JavGuruListViewModel @Inject constructor(
    private val javGuruRepo: Lazy<JavGuruRepo>,
) : SitePagedListViewModel<JavGuruSource, JavGuruListPage>() {

    override fun itemsOf(result: JavGuruListPage) = result.items

    override fun hasNextOf(result: JavGuruListPage) = result.hasNext

    override suspend fun fetch(src: JavGuruSource, page: Int): Result<JavGuruListPage> = when (src) {
        is JavGuruSource.Listing -> javGuruRepo.get().listing(src.path, page, src.sort)
        is JavGuruSource.Search -> javGuruRepo.get().search(src.query, page)
    }
}
