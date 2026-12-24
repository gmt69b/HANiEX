package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.post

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
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsImageLoader
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsSettings
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsRepo
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.list.STRAWBERRYFIELDS_CARD_RATIO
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
class StrawberryFieldsPhotosViewModel @Inject constructor(
    private val strawberryFieldsRepo: Lazy<StrawberryFieldsRepo>,
) : ViewModel() {
    private val _state = MutableStateFlow<StrawberryFieldsDetailState>(StrawberryFieldsDetailState.Loading)
    val state: StateFlow<StrawberryFieldsDetailState> = _state.asStateFlow()

    private var slug = ""
    private var job: Job? = null

    fun load(slug: String, force: Boolean = false) {
        if (!force && this.slug == slug && _state.value is StrawberryFieldsDetailState.Success) return
        this.slug = slug
        job?.cancel()
        _state.value = StrawberryFieldsDetailState.Loading
        job = viewModelScope.launch {
            val result = if (force) strawberryFieldsRepo.get().detail(slug) else strawberryFieldsRepo.get().detailCached(slug)
            result
                .onSuccess { _state.value = StrawberryFieldsDetailState.Success(it) }
                .onFailure { _state.value = StrawberryFieldsDetailState.Error(it.message ?: it.javaClass.simpleName) }
        }
    }
}

@Composable
fun StrawberryFieldsPhotosScreen(
    slug: String,
    onBack: () -> Unit,
    viewModel: StrawberryFieldsPhotosViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(slug) { viewModel.load(slug) }
    val detail = (state as? StrawberryFieldsDetailState.Success)?.detail

    SitePhotosScreen(
        screenTitle = stringResource(R.string.strawberryfields_section_photos, detail?.photos?.size ?: 0),
        photos = detail?.photos,
        thumbnails = detail?.thumbs,
        errorMessage = (state as? StrawberryFieldsDetailState.Error)?.message,
        imageLoader = StrawberryFieldsImageLoader.get(LocalContext.current),
        columns = StrawberryFieldsSettings.photoColumns,
        ratio = STRAWBERRYFIELDS_CARD_RATIO,
        folder = { listOf("StrawberryFields", strawberryFieldsSafeName(detail?.title.orEmpty())) },
        client = { StrawberryFieldsImageLoader.downloadClient() },
        headers = { StrawberryFieldsImageLoader.downloadHeaders(detail?.pageUrl) },
        onRetry = { viewModel.load(slug, force = true) },
        onBack = onBack,
    ) { start, dismiss ->
        if (detail != null) {
            StrawberryFieldsPhotoViewer(
                photos = detail.photos,
                initialIndex = start,
                title = detail.title,
                pageUrl = detail.pageUrl,
                onDismiss = dismiss,
            )
        }
    }
}
