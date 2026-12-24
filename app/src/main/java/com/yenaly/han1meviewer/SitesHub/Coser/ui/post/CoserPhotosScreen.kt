package com.yenaly.han1meviewer.SitesHub.Coser.ui.post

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
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserImageLoader
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserSettings
import com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserRepo
import com.yenaly.han1meviewer.SitesHub.Coser.ui.list.COSER_CARD_RATIO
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
class CoserPhotosViewModel @Inject constructor(
    private val coserRepo: Lazy<CoserRepo>,
) : ViewModel() {
    private val _state = MutableStateFlow<CoserDetailState>(CoserDetailState.Loading)
    val state: StateFlow<CoserDetailState> = _state.asStateFlow()

    private var slug = ""
    private var job: Job? = null

    fun load(slug: String, force: Boolean = false) {
        if (!force && this.slug == slug && _state.value is CoserDetailState.Success) return
        this.slug = slug
        job?.cancel()
        _state.value = CoserDetailState.Loading
        job = viewModelScope.launch {
            val result = if (force) coserRepo.get().detail(slug) else coserRepo.get().detailCached(slug)
            result
                .onSuccess { _state.value = CoserDetailState.Success(it) }
                .onFailure { _state.value = CoserDetailState.Error(it.message ?: it.javaClass.simpleName) }
        }
    }
}

@Composable
fun CoserPhotosScreen(
    slug: String,
    onBack: () -> Unit,
    viewModel: CoserPhotosViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(slug) { viewModel.load(slug) }
    val detail = (state as? CoserDetailState.Success)?.detail

    SitePhotosScreen(
        screenTitle = stringResource(R.string.coser_section_photos, detail?.photos?.size ?: 0),
        photos = detail?.photos,
        errorMessage = (state as? CoserDetailState.Error)?.message,
        imageLoader = CoserImageLoader.get(LocalContext.current),
        columns = CoserSettings.photoColumns,
        ratio = COSER_CARD_RATIO,
        folder = { listOf("Coser", coserSafeName(detail?.title.orEmpty())) },
        client = { CoserImageLoader.downloadClient() },
        headers = { CoserImageLoader.downloadHeaders(detail?.pageUrl) },
        onRetry = { viewModel.load(slug, force = true) },
        onBack = onBack,
    ) { start, dismiss ->
        if (detail != null) {
            CoserPhotoViewer(
                photos = detail.photos,
                initialIndex = start,
                title = detail.title,
                pageUrl = detail.pageUrl,
                onDismiss = dismiss,
            )
        }
    }
}
