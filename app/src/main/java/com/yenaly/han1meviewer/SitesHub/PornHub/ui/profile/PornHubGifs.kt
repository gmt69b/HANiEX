package com.yenaly.han1meviewer.SitesHub.PornHub.ui.profile

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.ImageLoader
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubImageLoader
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubGif
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubNetwork
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubRepo
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.shorts.SiteShort
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortsGrid
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortsPlayer
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortsSource
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** Plays Pornhub GIFs (looping MP4) in the shared shorts player, like RedGifs does. */
internal object PornHubGifsSource : SiteShortsSource {
    override val site: SiteType = SiteType.PORNHUB

    override val streamClient: OkHttpClient?
        get() = PornHubNetwork.get().sharedOkHttpClient

    override fun imageLoader(context: Context): ImageLoader? = PornHubImageLoader.get(context)
}

internal fun PornHubGif.toSiteShort(): SiteShort = SiteShort(
    id = id,
    title = title,
    // Left blank on purpose: the app cannot reopen a /gif/ page from history.
    pageUrl = "",
    videoUrl = mp4Url.ifBlank { webmUrl }.ifBlank { gifUrl },
    coverUrl = stillUrl,
    isGif = true,
)

data class PornHubGifsUiState(
    val items: List<PornHubGif> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PornHubGifsViewModel @Inject constructor(
    private val pornHubRepo: Lazy<PornHubRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(PornHubGifsUiState())
    val state: StateFlow<PornHubGifsUiState> = _state.asStateFlow()

    private var loadedPath: String? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun load(path: String, force: Boolean = false) {
        if (!force && loadedPath == path) return
        loadedPath = path
        nextUrl = null
        job?.cancel()
        _state.value = PornHubGifsUiState(isLoading = true)
        job = viewModelScope.launch {
            pornHubRepo.get().gifs(PornHubConstants.gifsUrl(path))
                .onSuccess { page ->
                    nextUrl = page.nextUrl
                    _state.value = PornHubGifsUiState(
                        items = page.items,
                        isLoading = false,
                        hasNext = nextUrl != null,
                    )
                }
                .onFailure { e ->
                    loadedPath = null
                    _state.value = PornHubGifsUiState(
                        isLoading = false,
                        error = e.message ?: e.javaClass.simpleName,
                    )
                }
        }
    }

    fun refresh() = loadedPath?.let { load(it, force = true) }

    fun loadMore() {
        val url = nextUrl ?: return
        val current = _state.value
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            pornHubRepo.get().gifs(url)
                .onSuccess { page ->
                    val known = _state.value.items.map { it.id }.toHashSet()
                    val fresh = page.items.filter { it.id !in known }
                    nextUrl = page.nextUrl?.takeIf { it != url && fresh.isNotEmpty() }
                    _state.update {
                        it.copy(
                            items = it.items + fresh,
                            isLoadingMore = false,
                            hasNext = nextUrl != null,
                        )
                    }
                }
                .onFailure { _state.update { it.copy(isLoadingMore = false, hasNext = false) } }
        }
    }
}

/** GIF tab of a performer page: thumbnail grid, tap to loop a GIF in the full-screen player. */
@Composable
fun PornHubGifsTab(
    path: String,
    modifier: Modifier = Modifier,
    viewModel: PornHubGifsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(path) { viewModel.load(path) }
    val shorts = remember(state.items) { state.items.map { it.toSiteShort() } }
    var playing by remember { mutableStateOf<Int?>(null) }
    val imageLoader = PornHubImageLoader.get(LocalContext.current)

    Box(modifier.fillMaxSize()) {
        when {
            state.isLoading && state.items.isEmpty() -> SiteLoadingContent()
            state.items.isEmpty() && state.error != null ->
                SiteErrorContent(message = state.error, onRetry = { viewModel.refresh() })
            state.items.isEmpty() -> SiteEmptyContent(hint = stringResource(R.string.pornhub_gifs_empty))
            else -> SiteShortsGrid(
                items = shorts,
                onOpen = { playing = it },
                imageLoader = imageLoader,
                hasMore = state.hasNext,
                loadingMore = state.isLoadingMore,
                onLoadMore = { viewModel.loadMore() },
                columns = 2,
            )
        }
    }

    playing?.let { start ->
        SiteShortsPlayer(
            source = PornHubGifsSource,
            items = shorts,
            initialIndex = start,
            onDismiss = { playing = null },
            hasMore = state.hasNext,
            onLoadMore = { viewModel.loadMore() },
        )
    }
}
