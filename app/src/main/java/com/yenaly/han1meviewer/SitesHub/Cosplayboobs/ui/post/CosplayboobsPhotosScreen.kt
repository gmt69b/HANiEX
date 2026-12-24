package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.post

import com.yenaly.han1meviewer.ui.component.SitePhotosScreen
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsSettings
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsRepo
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.COSPLAYBOOBS_CARD_RATIO
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

@HiltViewModel
class CosplayboobsPhotosViewModel @Inject constructor(
    private val cosplayboobsRepo: Lazy<CosplayboobsRepo>,
) : ViewModel() {
    private val _state = MutableStateFlow<CosplayboobsDetailState>(CosplayboobsDetailState.Loading)
    val state: StateFlow<CosplayboobsDetailState> = _state.asStateFlow()

    private var slug = ""
    private var job: Job? = null

    fun load(slug: String, force: Boolean = false) {
        if (!force && this.slug == slug && _state.value is CosplayboobsDetailState.Success) return
        this.slug = slug
        job?.cancel()
        _state.value = CosplayboobsDetailState.Loading
        job = viewModelScope.launch {
            val result = if (force) cosplayboobsRepo.get().detail(slug) else cosplayboobsRepo.get().detailCached(slug)
            result
                .onSuccess { _state.value = CosplayboobsDetailState.Success(it) }
                .onFailure { _state.value = CosplayboobsDetailState.Error(it.message ?: it.javaClass.simpleName) }
        }
    }
}

@Composable
fun CosplayboobsPhotosScreen(
    slug: String,
    onBack: () -> Unit,
    viewModel: CosplayboobsPhotosViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(slug) { viewModel.load(slug) }
    val detail = (state as? CosplayboobsDetailState.Success)?.detail

    SitePhotosScreen(
        screenTitle = stringResource(R.string.cosplayboobs_section_photos, detail?.photos?.size ?: 0),
        photos = detail?.photos,
        errorMessage = (state as? CosplayboobsDetailState.Error)?.message,
        imageLoader = CosplayboobsImageLoader.get(LocalContext.current),
        columns = CosplayboobsSettings.photoColumns,
        ratio = COSPLAYBOOBS_CARD_RATIO,
        folder = { listOf("Cosplayboobs", cosplayboobsSafeName(detail?.title.orEmpty())) },
        client = { CosplayboobsImageLoader.downloadClient() },
        headers = { CosplayboobsImageLoader.downloadHeaders(detail?.pageUrl) },
        onRetry = { viewModel.load(slug, force = true) },
        onBack = onBack,
    ) { start, dismiss ->
        if (detail != null) {
            CosplayboobsPhotoViewer(
                photos = detail.photos,
                initialIndex = start,
                title = detail.title,
                pageUrl = detail.pageUrl,
                onDismiss = dismiss,
            )
        }
    }
}
