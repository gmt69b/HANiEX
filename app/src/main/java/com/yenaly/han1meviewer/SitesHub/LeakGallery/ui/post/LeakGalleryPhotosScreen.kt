package com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.post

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
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryImageLoader
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGallerySettings
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.remote.LeakGalleryRepo
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.list.LEAKGALLERY_CARD_RATIO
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
class LeakGalleryPhotosViewModel @Inject constructor(
    private val leakGalleryRepo: Lazy<LeakGalleryRepo>,
) : ViewModel() {
    private val _state = MutableStateFlow<LeakGalleryDetailState>(LeakGalleryDetailState.Loading)
    val state: StateFlow<LeakGalleryDetailState> = _state.asStateFlow()

    private var slug = ""
    private var job: Job? = null

    fun load(slug: String, force: Boolean = false) {
        if (!force && this.slug == slug && _state.value is LeakGalleryDetailState.Success) return
        this.slug = slug
        job?.cancel()
        _state.value = LeakGalleryDetailState.Loading
        job = viewModelScope.launch {
            val result = if (force) leakGalleryRepo.get().detail(slug) else leakGalleryRepo.get().detailCached(slug)
            result
                .onSuccess { _state.value = LeakGalleryDetailState.Success(it) }
                .onFailure { _state.value = LeakGalleryDetailState.Error(it.message ?: it.javaClass.simpleName) }
        }
    }
}

@Composable
fun LeakGalleryPhotosScreen(
    slug: String,
    onBack: () -> Unit,
    viewModel: LeakGalleryPhotosViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(slug) { viewModel.load(slug) }
    val detail = (state as? LeakGalleryDetailState.Success)?.detail

    SitePhotosScreen(
        screenTitle = stringResource(R.string.leakgallery_section_photos, detail?.photos?.size ?: 0),
        photos = detail?.photos,
        errorMessage = (state as? LeakGalleryDetailState.Error)?.message,
        imageLoader = LeakGalleryImageLoader.get(LocalContext.current),
        columns = LeakGallerySettings.photoColumns,
        ratio = LEAKGALLERY_CARD_RATIO,
        folder = { listOf("LeakGallery", leakgallerySafeName(detail?.title.orEmpty())) },
        client = { LeakGalleryImageLoader.downloadClient() },
        headers = { LeakGalleryImageLoader.downloadHeaders(detail?.pageUrl) },
        onRetry = { viewModel.load(slug, force = true) },
        onBack = onBack,
    ) { start, dismiss ->
        if (detail != null) {
            LeakGalleryPhotoViewer(
                photos = detail.photos,
                initialIndex = start,
                title = detail.title,
                pageUrl = detail.pageUrl,
                onDismiss = dismiss,
            )
        }
    }
}
