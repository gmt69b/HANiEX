package com.yenaly.han1meviewer.SitesHub.Coomer.ui.post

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
import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerImageLoader
import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerSettings
import com.yenaly.han1meviewer.SitesHub.Coomer.data.remote.CoomerRepo
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.list.COOMER_CARD_RATIO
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
class CoomerPhotosViewModel @Inject constructor(
    private val coomerRepo: Lazy<CoomerRepo>,
) : ViewModel() {
    private val _state = MutableStateFlow<CoomerDetailState>(CoomerDetailState.Loading)
    val state: StateFlow<CoomerDetailState> = _state.asStateFlow()

    private var slug = ""
    private var job: Job? = null

    fun load(slug: String, force: Boolean = false) {
        if (!force && this.slug == slug && _state.value is CoomerDetailState.Success) return
        this.slug = slug
        job?.cancel()
        _state.value = CoomerDetailState.Loading
        job = viewModelScope.launch {
            val result = if (force) coomerRepo.get().detail(slug) else coomerRepo.get().detailCached(slug)
            result
                .onSuccess { _state.value = CoomerDetailState.Success(it) }
                .onFailure { _state.value = CoomerDetailState.Error(it.message ?: it.javaClass.simpleName) }
        }
    }
}

@Composable
fun CoomerPhotosScreen(
    slug: String,
    onBack: () -> Unit,
    viewModel: CoomerPhotosViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(slug) { viewModel.load(slug) }
    val detail = (state as? CoomerDetailState.Success)?.detail

    SitePhotosScreen(
        screenTitle = stringResource(R.string.coomer_section_photos, detail?.photos?.size ?: 0),
        photos = detail?.photos,
        errorMessage = (state as? CoomerDetailState.Error)?.message,
        imageLoader = CoomerImageLoader.get(LocalContext.current),
        columns = CoomerSettings.photoColumns,
        ratio = COOMER_CARD_RATIO,
        folder = { listOf("Coomer", coomerSafeName(detail?.title.orEmpty())) },
        client = { CoomerImageLoader.downloadClient() },
        headers = { CoomerImageLoader.downloadHeaders(detail?.pageUrl) },
        onRetry = { viewModel.load(slug, force = true) },
        onBack = onBack,
    ) { start, dismiss ->
        if (detail != null) {
            CoomerPhotoViewer(
                photos = detail.photos,
                initialIndex = start,
                title = detail.title,
                pageUrl = detail.pageUrl,
                onDismiss = dismiss,
            )
        }
    }
}
