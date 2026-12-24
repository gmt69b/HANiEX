package com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.home

import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyListPage
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote.CandidShinyRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

sealed interface CandidShinyListSource {

    data class Path(val path: String) : CandidShinyListSource
    data class Search(val query: String) : CandidShinyListSource
}

typealias CandidShinyListUiState = SiteListUiState

@HiltViewModel
class CandidShinyListViewModel @Inject constructor(
    private val candidShinyRepo: Lazy<CandidShinyRepo>,
) : SitePagedListViewModel<CandidShinyListSource, CandidShinyListPage>() {

    override fun itemsOf(result: CandidShinyListPage) = result.items

    override fun hasNextOf(result: CandidShinyListPage) = result.hasNext

    override suspend fun fetch(src: CandidShinyListSource, page: Int): Result<CandidShinyListPage> = when (src) {
        is CandidShinyListSource.Path -> candidShinyRepo.get().listing(src.path, page)
        is CandidShinyListSource.Search -> candidShinyRepo.get().search(src.query, page)
    }
}
