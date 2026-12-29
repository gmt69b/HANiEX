package com.yenaly.han1meviewer.SitesHub.Balbums.ui.album

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsConstants
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsDownloads
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsImageLoader
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFile
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFileKind
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteVideoActionBar
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private enum class FileFilter(val title: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
}

private fun BalbumsFile.matches(filter: FileFilter): Boolean = when (filter) {
    FileFilter.ALL -> true
    FileFilter.PHOTOS -> kind == BalbumsFileKind.IMAGE
    FileFilter.VIDEOS -> kind == BalbumsFileKind.VIDEO
}

private enum class FileSort(val title: String) {
    DEFAULT("Default"),
    DATE("Newest"),
    NAME("Name"),
    SIZE("Largest"),
}

// Album rows show dates as "HH:mm:ss dd/MM/yyyy"; rearrange so they compare as text.
private fun BalbumsFile.dateKey(): String {
    val time = dateText.substringBefore(' ')
    val day = dateText.substringAfter(' ', "").split('/').reversed().joinToString("")
    return "$day $time"
}

private fun BalbumsFile.sizeBytes(): Double {
    val number = sizeText.substringBefore(' ').replace(",", "").toDoubleOrNull() ?: return 0.0
    val power = "BKMGT".indexOf(sizeText.substringAfter(' ', "B").take(1).uppercase())
    return number * Math.pow(1024.0, power.coerceAtLeast(0).toDouble())
}

private fun List<BalbumsFile>.sortedFor(sort: FileSort): List<BalbumsFile> = when (sort) {
    FileSort.DEFAULT -> this
    FileSort.DATE -> sortedByDescending { it.dateKey() }
    FileSort.NAME -> sortedBy { it.name.lowercase() }
    FileSort.SIZE -> sortedByDescending { it.sizeBytes() }
}

private fun copyLines(context: Context, lines: List<String>) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Balbums", lines.joinToString("\n")))
}

@Composable
fun BalbumsAlbumScreen(
    code: String,
    onBack: () -> Unit,
    onOpenFile: (String) -> Unit,
    viewModel: BalbumsAlbumViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imageLoader = BalbumsImageLoader.get(context)
    var filter by rememberSaveable { mutableStateOf(FileFilter.ALL) }
    var sort by rememberSaveable { mutableStateOf(FileSort.DEFAULT) }
    var lightboxStart by remember { mutableIntStateOf(-1) }

    LaunchedEffect(code) { viewModel.load(code) }

    val visible = remember(state.files, filter, sort) {
        state.files.filter { it.matches(filter) }.sortedFor(sort)
    }
    val images = remember(state.files, sort) {
        state.files.filter { it.kind == BalbumsFileKind.IMAGE }.sortedFor(sort)
    }

    // Sorting is only correct over the whole album, so fetch the remaining pages.
    LaunchedEffect(sort, state.loadedPages, state.isLoadingMore) {
        if (sort != FileSort.DEFAULT && state.hasMorePages && !state.loadMoreFailed) {
            viewModel.loadNextPage()
        }
    }

    if (lightboxStart >= 0 && images.isNotEmpty()) {
        BalbumsPhotoLightbox(
            photos = images,
            startIndex = lightboxStart,
            title = state.title,
            onNearEnd = { viewModel.loadNextPage() },
            onDismiss = { lightboxStart = -1 },
        )
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(state.title.ifBlank { stringResource(R.string.balbums_album) }, maxLines = 1) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> SiteLoadingContent()
                state.error != null -> SiteErrorContent(
                    message = state.error.orEmpty(),
                    onRetry = { viewModel.retry() },
                )
                else -> {
                    val gridState = rememberLazyGridState()
                    val nearEnd by remember(gridState) {
                        derivedStateOf {
                            val info = gridState.layoutInfo
                            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                            info.totalItemsCount > 0 && last >= info.totalItemsCount - 6
                        }
                    }
                    LaunchedEffect(gridState, state.files.size, state.loadedPages) {
                        snapshotFlow { nearEnd }.distinctUntilChanged().filter { it }
                            .collect { viewModel.loadNextPage() }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(rememberVideoGridColumns().coerceAtLeast(2)),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp, top = 12.dp, end = 12.dp,
                            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = state.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                val facts = listOfNotNull(
                                    (state.fileCount ?: state.files.size).takeIf { it > 0 }?.let { "$it files" },
                                    state.sizeText,
                                ).joinToString(" • ")
                                if (facts.isNotBlank()) {
                                    Text(
                                        text = facts,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        item(key = "actions", span = { GridItemSpan(maxLineSpan) }) {
                            SiteVideoActionBar(
                                site = SiteType.BALBUMS,
                                videoCode = state.code,
                                title = state.title,
                                coverUrl = state.coverUrl,
                                webUrl = state.pageUrl,
                                onDownloadClick = {
                                    scope.launch {
                                        BalbumsDownloads.downloadAllImages(
                                            context = context,
                                            albumCode = state.code,
                                            title = state.title,
                                            loadedFiles = state.files,
                                            totalPages = state.totalPages,
                                        )
                                    }
                                },
                            )
                        }

                        item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
                            SiteChipRow(
                                options = FileFilter.entries,
                                selected = filter,
                                label = { it.title },
                                onSelect = { filter = it },
                                key = { it.name },
                                horizontalPadding = 0.dp,
                            )
                        }

                        item(key = "sort", span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                SiteChipRow(
                                    options = FileSort.entries,
                                    selected = sort,
                                    label = { it.title },
                                    onSelect = { sort = it },
                                    key = { it.name },
                                    horizontalPadding = 0.dp,
                                )
                                // Copies what is loaded and matches the filter.
                                Row {
                                    TextButton(onClick = { copyLines(context, visible.map { it.name }) }) {
                                        Text("Copy names (${visible.size})")
                                    }
                                    TextButton(onClick = {
                                        copyLines(context, visible.map {
                                            BalbumsConstants.fileUrl(BalbumsConstants.fileCode(it.slug))
                                        })
                                    }) {
                                        Text("Copy links (${visible.size})")
                                    }
                                }
                            }
                        }

                        if (visible.isEmpty() && !state.hasMorePages) {
                            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                                SiteEmptyContent(hint = stringResource(R.string.balbums_nothing_here))
                            }
                        }

                        items(visible, key = { it.slug }) { file ->
                            SiteVideoCard(
                                title = file.name,
                                coverUrl = file.thumbUrl,
                                onClick = {
                                    if (file.kind == BalbumsFileKind.IMAGE) {
                                        lightboxStart = images.indexOfFirst { it.slug == file.slug }
                                            .coerceAtLeast(0)
                                    } else onOpenFile(BalbumsConstants.fileCode(file.slug))
                                },
                                aspectRatio = 1f,
                                topEndBadge = file.kind.label(),
                                bottomStartBadge = file.sizeText.ifBlank { null },
                                subtitle = file.dateText.ifBlank { null },
                                imageLoader = imageLoader,
                                contentScale = ContentScale.Fit,
                                imageCard = true,
                                playlistCode = BalbumsConstants.fileCode(file.slug)
                                    .takeIf { file.kind == BalbumsFileKind.VIDEO },
                                playlistSite = SiteType.BALBUMS,
                            )
                        }

                        if (state.isLoadingMore) {
                            item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        } else if (state.loadMoreFailed) {
                            item(key = "retry", span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextButton(onClick = { viewModel.loadNextPage() }) {
                                        Text(stringResource(R.string.balbums_load_more_failed))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun BalbumsFileKind.label(): String = when (this) {
    BalbumsFileKind.IMAGE -> "IMG"
    BalbumsFileKind.VIDEO -> "VIDEO"
    BalbumsFileKind.AUDIO -> "AUDIO"
    BalbumsFileKind.FILE -> "FILE"
}
