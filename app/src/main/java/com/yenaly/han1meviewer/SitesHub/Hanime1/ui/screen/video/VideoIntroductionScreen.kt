package com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.video

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.FilledTonalIconButton
import com.yenaly.han1meviewer.logic.filter.applyKeywordDisplayFilter
import com.yenaly.han1meviewer.ui.component.filter.rememberContentFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.minimumInteractiveComponentSize
import com.yenaly.han1meviewer.ui.component.forwardPlaceholderScroll
import com.yenaly.han1meviewer.ui.component.text.NoNewlineTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import com.yenaly.han1meviewer.ui.component.text.rejectOverLengthTransformation
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.ui.component.PlaylistDownloadButton
import com.yenaly.han1meviewer.worker.PlaylistSources
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.util.translatedDescription
import com.yenaly.han1meviewer.util.translatedTitle
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ResolutionLinkMap
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.HanimeVideo
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import com.yenaly.han1meviewer.ui.component.BottomSheetHandler
import com.yenaly.han1meviewer.ui.component.ExpandableRichText
import com.yenaly.han1meviewer.ui.component.PawSwitch
import com.yenaly.han1meviewer.ui.component.TagChipGroup
import com.yenaly.han1meviewer.ui.component.VideoCardItem
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.content.ErrorContent
import com.yenaly.han1meviewer.ui.component.content.LoadingContent
import com.yenaly.han1meviewer.ui.component.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.lazy.LazyRow
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.ui.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.preview.fakeVideoIntroduction
import com.yenaly.han1meviewer.ui.screen.rememberCardResponsiveWidth
import com.yenaly.han1meviewer.ui.screen.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import com.yenaly.han1meviewer.ui.theme.VideoNormalCardMinWidth
import com.yenaly.han1meviewer.ui.theme.VideoSimplifiedCardMinWidth
import com.yenaly.han1meviewer.util.DisplayTextLocalizer
import com.yenaly.han1meviewer.util.toSimplified
import com.yenaly.han1meviewer.util.toTraditional
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.videogrid.BatchQualityDialog
import com.yenaly.han1meviewer.worker.PlaylistDownloader
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format

private val previewSafeDateFormat = LocalDate.Formats.ISO

private const val MAX_GROUP_SUGGESTIONS = 8
private val GroupSuggestionMenuMaxHeight = 180.dp

private const val GROUP_NAME_MAX_LINES = 3

private const val DIALOG_CONTENT_HEIGHT_RATIO = 0.6f

data class DownloadPromptState(
    val newQuality: String,
    val oldQuality: String? = null,
)

@Composable
fun VideoIntroductionScreen(
    video: HanimeVideo?,
    state: VideoLoadingState<HanimeVideo>,
    fromDownload: Boolean,
    hideRelatedInIntro: Boolean,
    shareText: String,
    playlistInitialIndex: Int?,
    introFirstVisibleItemIndex: Int,
    introFirstVisibleItemScrollOffset: Int,
    downloadPrompt: DownloadPromptState?,
    onRetry: () -> Unit,
    onOpenVideo: (HanimeInfo) -> Unit,
    onOpenArtist: (HanimeVideo.Artist) -> Unit,
    onNavigateToSearch: (String) -> Unit,
    onToggleSubscribe: (HanimeVideo.Artist) -> Unit,
    onToggleFavorite: () -> Unit,
    onRateVideo: (Boolean) -> Unit,
    onManageMyList: (List<String>, List<Boolean>) -> Unit,
    onQuickCheckIn: (CheckInRecordEntity) -> Unit,
    onPrepareDownload: (String) -> Unit,
    onDismissDownloadPrompt: () -> Unit,

    onConfirmDownloadPrompt: (autoGroupName: String?) -> Unit,
    onRequestOpenOfficialDownloadPage: () -> Unit,
    onRequestOpenDownloadPermissionSettings: () -> Unit,
    onShare: () -> Unit,
    onCopyShareText: () -> Unit,
    onOpenWebPage: () -> Unit,
    onOpenExternalPlayer: () -> Unit,
    onOpenOriginalComic: (() -> Unit)?,
    onCopyText: (String) -> Unit,
    onShowAllPlaylist: (() -> Unit)?,
    onPlaylistScrollChange: (Int) -> Unit,
    onIntroductionScrollChange: (Int, Int) -> Unit,
    onIntroductionLinkClick: (String) -> Unit,
    downloadGroups: List<DownloadGroupEntity> = emptyList(),

    recommendedGroupId: Int? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val maxScreenWidth = LocalWindowInfo.current.containerSize.width.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = maxScreenWidth)
            .forwardPlaceholderScroll(
                video == null && state !is VideoLoadingState.Success &&
                        LocalVideoHeaderScrollConnection.current != null
            )
    ) {
        val currentVideo = video ?: (state as? VideoLoadingState.Success)?.info
        val loadingHint = rememberRandomLoadingHint()
        when {
            currentVideo != null -> VideoIntroductionContent(
                video = currentVideo,
                fromDownload = fromDownload,
                hideRelatedInIntro = hideRelatedInIntro,
                shareText = shareText,
                playlistInitialIndex = playlistInitialIndex,
                introFirstVisibleItemIndex = introFirstVisibleItemIndex,
                introFirstVisibleItemScrollOffset = introFirstVisibleItemScrollOffset,
                downloadPrompt = downloadPrompt,
                onOpenVideo = onOpenVideo,
                onOpenArtist = onOpenArtist,
                onNavigateToSearch = onNavigateToSearch,
                onToggleSubscribe = onToggleSubscribe,
                onToggleFavorite = onToggleFavorite,
                onRateVideo = onRateVideo,
                onManageMyList = onManageMyList,
                onQuickCheckIn = onQuickCheckIn,
                onPrepareDownload = onPrepareDownload,
                onDismissDownloadPrompt = onDismissDownloadPrompt,
                onConfirmDownloadPrompt = onConfirmDownloadPrompt,
                onRequestOpenOfficialDownloadPage = onRequestOpenOfficialDownloadPage,
                onRequestOpenDownloadPermissionSettings = onRequestOpenDownloadPermissionSettings,
                onShare = onShare,
                onCopyShareText = onCopyShareText,
                onOpenWebPage = onOpenWebPage,
                onOpenExternalPlayer = onOpenExternalPlayer,
                onOpenOriginalComic = onOpenOriginalComic,
                onCopyText = onCopyText,
                onShowAllPlaylist = onShowAllPlaylist,
                onPlaylistScrollChange = onPlaylistScrollChange,
                onIntroductionScrollChange = onIntroductionScrollChange,
                onIntroductionLinkClick = onIntroductionLinkClick,
                downloadGroups = downloadGroups,
                recommendedGroupId = recommendedGroupId,
                footer = footer,
            )

            state is VideoLoadingState.Error -> ErrorContent(
                title = stringResource(R.string.load_failed_retry),
                message = state.throwable.message,
                onRetry = onRetry,
                modifier = Modifier.align(Alignment.Center),
            )

            state is VideoLoadingState.NoContent -> EmptyContent(
                hint = stringResource(R.string.video_might_not_exist),
            )

            else -> LoadingContent(
                modifier = Modifier.align(Alignment.Center),
                message = loadingHint,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VideoIntroductionContent(
    video: HanimeVideo,
    fromDownload: Boolean,
    hideRelatedInIntro: Boolean,
    shareText: String,
    playlistInitialIndex: Int?,
    introFirstVisibleItemIndex: Int,
    introFirstVisibleItemScrollOffset: Int,
    downloadPrompt: DownloadPromptState?,
    onOpenVideo: (HanimeInfo) -> Unit,
    onOpenArtist: (HanimeVideo.Artist) -> Unit,
    onNavigateToSearch: (String) -> Unit,
    onToggleSubscribe: (HanimeVideo.Artist) -> Unit,
    onToggleFavorite: () -> Unit,
    onRateVideo: (Boolean) -> Unit,
    onManageMyList: (List<String>, List<Boolean>) -> Unit,
    onQuickCheckIn: (CheckInRecordEntity) -> Unit,
    onPrepareDownload: (String) -> Unit,
    onDismissDownloadPrompt: () -> Unit,
    onConfirmDownloadPrompt: (autoGroupName: String?) -> Unit,
    onRequestOpenOfficialDownloadPage: () -> Unit,
    onRequestOpenDownloadPermissionSettings: () -> Unit,
    onShare: () -> Unit,
    onCopyShareText: () -> Unit,
    onOpenWebPage: () -> Unit,
    onOpenExternalPlayer: () -> Unit,
    onOpenOriginalComic: (() -> Unit)?,
    onCopyText: (String) -> Unit,
    onShowAllPlaylist: (() -> Unit)?,
    onPlaylistScrollChange: (Int) -> Unit,
    onIntroductionScrollChange: (Int, Int) -> Unit,
    onIntroductionLinkClick: (String) -> Unit,
    downloadGroups: List<DownloadGroupEntity>,
    recommendedGroupId: Int?,
    footer: (@Composable () -> Unit)?,
) {
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = introFirstVisibleItemIndex,
        initialFirstVisibleItemScrollOffset = introFirstVisibleItemScrollOffset,
    )
    var showPlaylistSheet by remember { mutableStateOf(false) }
    var showQuickCheckInDialog by remember { mutableStateOf(false) }
    var showMyListDialog by remember { mutableStateOf(false) }
    var showDownloadQualityDialog by remember { mutableStateOf(false) }
    var showPermissionSettingsDialog by remember { mutableStateOf(false) }

    if (showDownloadQualityDialog) {
        DownloadQualityDialog(
            videoUrls = video.videoUrls,
            onDismiss = { showDownloadQualityDialog = false },
            onOpenOfficial = {
                showDownloadQualityDialog = false
                onRequestOpenOfficialDownloadPage()
            },
            onSelectQuality = { quality ->
                showDownloadQualityDialog = false
                onPrepareDownload(quality)
            },
        )
    }

    if (downloadPrompt != null) {
        DownloadConfirmDialog(
            video = video,
            prompt = downloadPrompt,
            groups = downloadGroups,
            recommendedGroupId = recommendedGroupId,
            onDismiss = onDismissDownloadPrompt,
            onConfirm = onConfirmDownloadPrompt,
            onOpenOfficial = {
                onDismissDownloadPrompt()
                onRequestOpenOfficialDownloadPage()
            },
        )
    }

    if (showPermissionSettingsDialog) {
        PermissionSettingsDialog(
            onDismiss = { showPermissionSettingsDialog = false },
            onConfirm = {
                showPermissionSettingsDialog = false
                onRequestOpenDownloadPermissionSettings()
            },
        )
    }

    var reverseSeriesOrder by remember { mutableStateOf(Preferences.reverseSeriesOrder) }
    val openedReversed = remember { reverseSeriesOrder }
    val orderedPlaylist = remember(video.playlist, reverseSeriesOrder) {
        video.playlist?.inPlaybackOrder(reverseSeriesOrder)
    }

    if (showPlaylistSheet && video.playlist != null) {
        PlaylistBottomSheet(
            playlist = video.playlist,
            reverseSeriesOrder = reverseSeriesOrder,
            onReverseSeriesOrderChange = { checked ->
                reverseSeriesOrder = checked
                Preferences.preferenceSp.edit {
                    putBoolean(SettingsPreferenceKeys.REVERSE_SERIES_ORDER, checked)
                }
            },
            onDismiss = { showPlaylistSheet = false },
            onOpenVideo = {
                showPlaylistSheet = false
                onOpenVideo(it)
            },
        )
    }

    if (showQuickCheckInDialog) {
        QuickCheckInDialog(
            video = video,
            onDismiss = { showQuickCheckInDialog = false },
            onConfirm = {
                onQuickCheckIn(it)
                showQuickCheckInDialog = false
            },
        )
    }

    if (showMyListDialog && video.myList != null) {
        MyListDialog(
            myList = video.myList,
            onDismiss = { showMyListDialog = false },
            onConfirm = { selectedStates ->
                onManageMyList(video.myList.titleArray.toList(), selectedStates)
                showMyListDialog = false
            },
        )
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            onIntroductionScrollChange(index, offset)
        }
    }

    LazyColumn(
        state = listState,
        enableItemAnimation = false,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 6.dp,
            top = 12.dp,
            end = 6.dp,
            bottom = 24.dp + bottomInset
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        video.artist?.let { artist ->
            item(key = "artist") {
                ArtistSection(
                    artist = artist,
                    onOpenArtist = { onOpenArtist(artist) },
                    onToggleSubscribe = { onToggleSubscribe(artist) },
                )
            }
        }

        item(key = "title") {
            TitleSection(video = video, onCopyText = onCopyText)
        }

        item(key = "meta") {
            MetaSection(
                video = video,
                fromDownload = fromDownload,
                onRateVideo = onRateVideo,
            )
        }

        item(key = "intro") {
            ExpandableIntroductionSection(
                introduction = video.introduction.orEmpty(),
                onIntroductionLinkClick = onIntroductionLinkClick,
            )
        }

        if (!fromDownload) {
            item(key = "actions") {
                ActionSection(
                    isFav = video.isFav,
                    hasOriginalComic = !video.originalComic.isNullOrBlank(),
                    onQuickCheckIn = { showQuickCheckInDialog = true },
                    onOpenOriginalComic = onOpenOriginalComic,
                    onToggleFavorite = onToggleFavorite,
                    onManageMyList = { showMyListDialog = true },
                    onDownload = { showDownloadQualityDialog = true },
                    onShare = onShare,
                    onCopyShareText = onCopyShareText,
                    onOpenWebPage = onOpenWebPage,
                    onOpenExternalPlayer = onOpenExternalPlayer,
                )
            }
        }

        if (video.tags.isNotEmpty()) {
            item(key = "tags") {
                TagsSection(
                    tags = video.tags,
                    onTagClick = onNavigateToSearch,
                )
            }
        }

        if (!fromDownload && video.playlist != null && video.playlist.video.isNotEmpty()) {
            item(key = "playlist") {
                PlaylistSection(
                    playlist = orderedPlaylist ?: video.playlist,
                    initialIndex = playlistInitialIndex.takeIf { reverseSeriesOrder == openedReversed },
                    onOpenVideo = onOpenVideo,
                    onShowAllPlaylist = if (onShowAllPlaylist != null) {
                        { showPlaylistSheet = true }
                    } else {
                        null
                    },
                    onPlaylistScrollChange = onPlaylistScrollChange,
                )
            }
        }

        if (!fromDownload && !hideRelatedInIntro && video.relatedHanimes.isNotEmpty()) {
            item(key = "related") {
                RelatedVideosSection(
                    videos = video.relatedHanimes,
                    onOpenVideo = onOpenVideo,
                )
            }
        }

        if (footer != null) {
            item(key = "footer") {
                footer()
            }
        }
    }
}

@Composable
private fun DownloadQualityDialog(
    videoUrls: ResolutionLinkMap,
    onDismiss: () -> Unit,
    onOpenOfficial: () -> Unit,
    onSelectQuality: (String) -> Unit,
) {
    val qualities = videoUrls.keys.toList()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.download)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                qualities.forEach { quality ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = false,
                                onClick = {
                                    if (quality == com.yenaly.han1meviewer.HanimeResolution.RES_UNKNOWN) {
                                        onOpenOfficial()
                                    } else {
                                        onSelectQuality(quality)
                                    }
                                },
                            )
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(quality)
                        if (quality == com.yenaly.han1meviewer.HanimeResolution.RES_UNKNOWN) {
                            Text(
                                text = stringResource(R.string.go_to_official),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private fun String.toChineseScript(traditional: Boolean): String {
    return if (traditional) toTraditional() else toSimplified()
}

private fun HanimeVideo.suggestedGroupName(
    nameFromSeriesName: Boolean,
    traditional: Boolean,
): String {
    val videoTitle = chineseTitle?.takeIf { it.isNotBlank() } ?: title
    val seriesName = playlist?.playlistName?.takeIf { it.isNotBlank() }
    val baseName = if (nameFromSeriesName) seriesName ?: videoTitle else videoTitle
    return baseName.toChineseScript(traditional)
}

private fun DownloadGroupEntity.matchesGroupQuery(query: String): Boolean {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return true
    if (name.contains(trimmed, ignoreCase = true)) return true
    return name.toSimplified().contains(trimmed.toSimplified(), ignoreCase = true)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun DownloadConfirmDialog(
    video: HanimeVideo,
    prompt: DownloadPromptState,
    groups: List<DownloadGroupEntity>,
    recommendedGroupId: Int?,
    onDismiss: () -> Unit,
    onConfirm: (autoGroupName: String?) -> Unit,
    onOpenOfficial: () -> Unit,
) {
    var autoGroup by remember { mutableStateOf(Preferences.downloadAutoGroup) }
    var nameFromSeriesName by remember {
        mutableStateOf(Preferences.downloadGroupNameFromSeriesName)
    }
    var nameTraditional by remember { mutableStateOf(Preferences.downloadGroupNameTraditional) }
    var groupName by remember {
        mutableStateOf(video.suggestedGroupName(nameFromSeriesName, nameTraditional))
    }
    var groupNameExpanded by remember { mutableStateOf(false) }

    var groupNameEdited by remember { mutableStateOf(false) }

    val recommendedGroup = remember(groups, recommendedGroupId) {
        groups.firstOrNull { it.id == recommendedGroupId }
    }

    LaunchedEffect(recommendedGroup) {
        if (recommendedGroup != null && !groupNameEdited) {
            groupName = recommendedGroup.name
        }
    }

    fun regenerateGroupName() {
        if (!groupNameEdited) {
            groupName = video.suggestedGroupName(nameFromSeriesName, nameTraditional)
        }
    }

    fun onNameSourceChange(fromSeriesName: Boolean) {
        nameFromSeriesName = fromSeriesName
        Preferences.downloadGroupNameFromSeriesName = fromSeriesName
        regenerateGroupName()
    }

    fun onScriptConversionChange(toTraditional: Boolean) {
        nameTraditional = toTraditional
        Preferences.downloadGroupNameTraditional = toTraditional
        regenerateGroupName()
    }

    val selectableGroups = remember(groups) {
        groups.filter { it.id != DownloadGroupEntity.DEFAULT_GROUP_ID }
    }
    val groupSuggestions = remember(groupName, selectableGroups) {
        selectableGroups.filter { it.matchesGroupQuery(groupName) }
            .take(MAX_GROUP_SUGGESTIONS)
    }

    val trimmedGroupName = groupName.trim()
    val existingGroup = groups.firstOrNull { it.name == trimmedGroupName }
    val suggestionsExpanded = groupNameExpanded && groupSuggestions.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (prompt.oldQuality != null) R.string.sure_to_redownload else R.string.sure_to_download
                )
            )
        },
        text = {
            BoxWithConstraints {
                Column(
                    modifier = Modifier
                        .heightIn(max = maxHeight * DIALOG_CONTENT_HEIGHT_RATIO)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(stringResource(R.string.download_video_detail_below))
                    prompt.oldQuality?.let {
                        Text(stringResource(R.string.check_video_exists_in_download, it))
                    }
                    Text(stringResource(R.string.name_with_colon) + video.title)
                    Text(
                        stringResource(R.string.quality_with_colon) + if (
                            prompt.oldQuality != null && prompt.oldQuality != prompt.newQuality
                        ) {
                            "${prompt.oldQuality} → ${prompt.newQuality}"
                        } else {
                            prompt.newQuality
                        }
                    )
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(stringResource(R.string.download_auto_group))
                            when {
                                !autoGroup -> Text(
                                    text = stringResource(R.string.download_auto_group_summary),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                existingGroup != null -> DownloadGroupTargetHint(
                                    icon = Icons.Outlined.FolderOpen,
                                    text = stringResource(
                                        R.string.download_auto_group_reuse,
                                        existingGroup.name,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )

                                else -> DownloadGroupTargetHint(
                                    icon = Icons.Outlined.CreateNewFolder,
                                    text = stringResource(
                                        R.string.download_auto_group_create,
                                        trimmedGroupName,
                                    ),
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                        PawSwitch(
                            checked = autoGroup,
                            onCheckedChange = { checked ->
                                autoGroup = checked
                                Preferences.downloadAutoGroup = checked
                            },
                        )
                    }
                    if (autoGroup) {
                        ExposedDropdownMenuBox(
                            expanded = suggestionsExpanded,
                            onExpandedChange = { groupNameExpanded = it },
                        ) {
                            OutlinedTextField(
                                state = rememberSyncedTextFieldState(groupName, {
                                    groupName = it
                                    groupNameEdited = true
                                    groupNameExpanded = true
                                }),
                                inputTransformation = NoNewlineTransformation,
                                label = { Text(stringResource(R.string.group_name)) },
                                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = GROUP_NAME_MAX_LINES),
                                trailingIcon = {
                                    if (groupName.isNotEmpty()) {
                                        IconButton(
                                            onClick = {

                                                groupName = ""
                                                groupNameEdited = false
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Clear,
                                                contentDescription = stringResource(R.string.close),
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
                            )
                            ExposedDropdownMenu(
                                expanded = suggestionsExpanded,
                                onDismissRequest = { groupNameExpanded = false },
                                modifier = Modifier.heightIn(max = GroupSuggestionMenuMaxHeight),
                            ) {
                                groupSuggestions.forEach { group ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = group.name,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        onClick = {
                                            groupName = group.name
                                            groupNameEdited = true
                                            groupNameExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                        DownloadGroupOptionRow(
                            label = stringResource(R.string.download_group_title_from),
                            options = listOf(
                                stringResource(R.string.download_group_title_from_video_title) to false,
                                stringResource(R.string.download_group_title_from_series_name) to true,
                            ),
                            selected = nameFromSeriesName,
                            onSelect = ::onNameSourceChange,
                        )
                        DownloadGroupOptionRow(
                            label = stringResource(R.string.download_group_name_quick_tc_sc_conversion),
                            options = listOf(
                                stringResource(R.string.download_group_script_simplified) to false,
                                stringResource(R.string.download_group_script_traditional) to true,
                            ),
                            selected = nameTraditional,
                            onSelect = ::onScriptConversionChange,
                        )
                    }
                    Text(
                        text = stringResource(R.string.after_download_tips),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val target = trimmedGroupName.takeIf { autoGroup && it.isNotEmpty() }
                    onConfirm(target)
                },
                enabled = !autoGroup || trimmedGroupName.isNotEmpty(),
            ) {
                Text(stringResource(R.string.sure))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onOpenOfficial) {
                    Text(stringResource(R.string.go_to_official))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.no))
                }
            }
        },
    )
}

@Composable
private fun DownloadGroupTargetHint(
    icon: ImageVector,
    text: String,
    color: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color,
        )
    }
}

@Composable
private fun <T> DownloadGroupOptionRow(
    label: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (text, value) ->
                FilterChip(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    label = { Text(text) },
                )
            }
        }
    }
}

@Composable
private fun PermissionSettingsDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings)) },
        text = { Text(stringResource(R.string.storage_permission_settings_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.go_to_settings))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun QuickCheckInDialog(
    video: HanimeVideo,
    onDismiss: () -> Unit,
    onConfirm: (CheckInRecordEntity) -> Unit,
) {
    var feeling by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(video.title) },
        text = {
            OutlinedTextField(
                state = rememberSyncedTextFieldState(feeling, { feeling = it }),
                inputTransformation = rejectOverLengthTransformation(200),
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.dialog_feeling_hint)) },
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3),
                supportingText = {
                    Text("${feeling.length}/200")
                },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val time = java.time.LocalTime.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                    val sep = "\u001E"
                    val record = CheckInRecordEntity(
                        date = java.time.LocalDate.now().toString(),
                        time = time,
                        type = com.yenaly.han1meviewer.logic.entity.CheckInType.MASTURBATION.storeName,
                        sideDishes = "${video.title}$sep${video.playlist?.video?.firstOrNull { it.isPlaying }?.videoCode ?: ""}".removeSuffix(
                            sep
                        ),
                        feeling = feeling,
                    )
                    onConfirm(record)
                }
            ) {
                Text(stringResource(R.string.dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
    )
}

@Composable
private fun MyListDialog(
    myList: HanimeVideo.MyList,
    onDismiss: () -> Unit,
    onConfirm: (List<Boolean>) -> Unit,
) {
    var selectedStates by remember(myList.myListInfo) {
        mutableStateOf(myList.myListInfo.map { it.isSelected })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_to_playlist)) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(myList.myListInfo.indices.toList()) { index ->
                    val info = myList.myListInfo[index]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = selectedStates[index],
                                onValueChange = { checked ->
                                    selectedStates =
                                        selectedStates.toMutableList().also { it[index] = checked }
                                },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Checkbox(
                            checked = selectedStates[index],
                            onCheckedChange = null,
                        )
                        Text(info.title)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedStates) }) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.back))
            }
        },
    )
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistBottomSheet(
    playlist: HanimeVideo.Playlist,
    reverseSeriesOrder: Boolean,
    onReverseSeriesOrderChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onOpenVideo: (HanimeInfo) -> Unit,
) {

    val uniquePlaylistVideos = remember(playlist) {
        playlist.video.distinctBy { it.videoCode }
    }
    val orderedVideos = remember(playlist, reverseSeriesOrder) {
        playlist.inPlaybackOrder(reverseSeriesOrder).video
    }
    val playingIndex = remember(orderedVideos) {
        orderedVideos.indexOfFirst { it.isPlaying }.coerceAtLeast(0)
    }
    var autoPlayNext by remember { mutableStateOf(Preferences.autoPlayNext) }
    val context = LocalContext.current
    var selectionMode by remember(playlist) { mutableStateOf(false) }
    var selectedCodes by remember(playlist) { mutableStateOf<Set<String>>(emptySet()) }
    var qualityDialogVisible by remember(playlist) { mutableStateOf(false) }
    val uniqueCodes = remember(uniquePlaylistVideos) { uniquePlaylistVideos.map { it.videoCode }.toSet() }
    val allSelected = uniqueCodes.isNotEmpty() && selectedCodes.size == uniqueCodes.size

    BatchQualityDialog(
        visible = qualityDialogVisible,
        selectedCount = selectedCodes.size,
        onConfirm = { quality ->
            val targets = uniquePlaylistVideos
                .filter { it.videoCode in selectedCodes }
            qualityDialogVisible = false
            selectionMode = false
            selectedCodes = emptySet()
            PlaylistDownloader.instance().startWithQuality(
                context = context,
                key = "selected-series:${targets.map { it.videoCode }.hashCode()}",
                name = playlist.playlistName.orEmpty(),
                quality = quality,
                load = { PlaylistSources.instance().itemsOf(SiteType.HANIME, targets) },
            )
        },
        onDismiss = { qualityDialogVisible = false },
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        dragHandle = { BottomSheetHandler() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            PlaylistBottomSheetHeader(
                playlistName = playlist.playlistName,
                videoCount = playlist.video.size,
                selectionMode = selectionMode,
                selectedCount = selectedCodes.size,
                allSelected = allSelected,
                autoPlayNext = autoPlayNext,
                onAutoPlayNextChange = { checked ->
                    autoPlayNext = checked
                    Preferences.preferenceSp.edit {
                        putBoolean(SettingsPreferenceKeys.AUTO_PLAY_NEXT, checked)
                    }
                },
                reverseSeriesOrder = reverseSeriesOrder,
                onReverseSeriesOrderChange = onReverseSeriesOrderChange,
                onToggleSelectAll = {
                    selectedCodes = if (allSelected) emptySet() else uniqueCodes
                },
                onDownloadSelected = { qualityDialogVisible = true },
                onEnterSelectionMode = {
                    selectionMode = true
                    selectedCodes = emptySet()
                },
                onExitSelectionMode = {
                    selectionMode = false
                    selectedCodes = emptySet()
                },
            )

            PlaylistDownloadButton(
                key = "series:${uniquePlaylistVideos.firstOrNull()?.videoCode}",
                name = playlist.playlistName.orEmpty(),
                modifier = Modifier.padding(horizontal = 8.dp),
            ) { PlaylistSources.instance().itemsOf(SiteType.HANIME, uniquePlaylistVideos) }

            Spacer(modifier = Modifier.height(12.dp))

            val listState = remember(orderedVideos, playingIndex) {
                LazyListState(firstVisibleItemIndex = playingIndex)
            }
            LaunchedEffect(listState) {
                listState.scrollToItem(playingIndex)
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(orderedVideos, key = { it.videoCode }) { item ->
                    val isSelected = item.videoCode in selectedCodes
                    val toggleSelect = {
                        selectedCodes = if (isSelected) {
                            selectedCodes - item.videoCode
                        } else {
                            selectedCodes + item.videoCode
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    selectionMode && isSelected ->
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    item.isPlaying ->
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    else ->
                                        MaterialTheme.colorScheme.surface
                                }
                            )
                            .combinedClickable(
                                enabled = selectionMode || !item.isPlaying,
                                onClick = {
                                    if (selectionMode) toggleSelect() else onOpenVideo(item)
                                },
                                onLongClick = {
                                    if (!selectionMode) {
                                        selectionMode = true
                                        selectedCodes = setOf(item.videoCode)
                                    } else {
                                        toggleSelect()
                                    }
                                },
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (selectionMode) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { toggleSelect() },
                            )
                        }
                        AsyncImage(
                            model = item.coverUrl,
                            contentDescription = item.title,
                            modifier = Modifier
                                .width(100.dp)
                                .height(66.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (item.isPlaying) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.currentArtist.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.isPlaying) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.duration.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.isPlaying) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.views.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.isPlaying) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.uploadTime.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.isPlaying) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (item.isPlaying) {
                            Text(
                                text = stringResource(R.string.now_playing),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistSection(
    artist: HanimeVideo.Artist,
    onOpenArtist: () -> Unit,
    onToggleSubscribe: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onOpenArtist, onLongClick = null)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = artist.avatarUrl,
                contentDescription = artist.name,
                modifier = Modifier
                    .size(52.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape),
                contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = artist.genre,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            artist.post?.let {
                if (artist.isSubscribed) {
                    OutlinedButton(
                        onClick = onToggleSubscribe,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(text = stringResource(R.string.subscribed))
                    }
                } else {
                    Button(onClick = onToggleSubscribe) {
                        Text(text = stringResource(R.string.subscribe))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TitleSection(video: HanimeVideo, onCopyText: (String) -> Unit) {
    val primaryTitle = video.chineseTitle?.takeIf { it.isNotBlank() } ?: video.title
    val secondaryTitle = video.title.takeIf { it != primaryTitle }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SelectionContainer {
            Text(
                text = translatedTitle(primaryTitle),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.combinedClickable(
                    onClick = {},
                    onLongClick = { },
                )
            )
        }

        secondaryTitle?.let {
            SelectionContainer {
                Text(
                    text = translatedTitle(it),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = { },
                    )
                )
            }
        }
    }
}

@Composable
private fun MetaSection(
    video: HanimeVideo,
    fromDownload: Boolean,
    onRateVideo: (Boolean) -> Unit,
) {
    val viewsText = if (fromDownload) {
        stringResource(R.string.s_view_times, "0721")
    } else {
        DisplayTextLocalizer.localizeViews(video.views.toString())
    }
    val uploadTime = video.uploadTime?.format(previewSafeDateFormat).orEmpty()

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!fromDownload && video.ratingCount != null) {
            VideoRatingButtons(
                video = video,
                onRateVideo = onRateVideo,
            )
        }
        MetaInfoItem(
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            },
            text = viewsText,
        )

        MetaInfoItem(
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            },
            text = uploadTime,
        )
    }
}

@Composable
private fun MetaInfoItem(
    icon: @Composable () -> Unit,
    text: String,
) {
    Row(
        modifier = Modifier.height(32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icon()
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VideoRatingButtons(
    video: HanimeVideo,
    onRateVideo: (Boolean) -> Unit,
) {
    val likeContentColor by animateColorAsState(
        targetValue = if (video.isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "LikeColor"
    )
    val likeContainerColor by animateColorAsState(
        targetValue = if (video.isFav) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
        },
        label = "LikeContainer"
    )

    val dislikeContentColor by animateColorAsState(
        targetValue = if (video.isUnlike) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "DislikeColor"
    )
    val dislikeContainerColor by animateColorAsState(
        targetValue = if (video.isUnlike) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
        },
        label = "DislikeContainer"
    )

    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                .background(likeContainerColor)
                .combinedClickable(onClick = { onRateVideo(true) })
                .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector =
                    if (video.isFav) Icons.Filled.ThumbUp
                    else Icons.Outlined.ThumbUp,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = likeContentColor,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "${video.likeRatio ?: 0}% (${video.ratingCount ?: 0})",
                style = MaterialTheme.typography.labelMedium,
                color = likeContentColor,
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(32.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        )

        Box(
            modifier = Modifier
                .size(width = 34.dp, height = 32.dp)
                .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
                .background(dislikeContainerColor)
                .combinedClickable(onClick = { onRateVideo(false) }),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector =
                    if (video.isUnlike) Icons.Filled.ThumbDown
                    else Icons.Outlined.ThumbDown,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = dislikeContentColor
            )
        }
    }
}

@Composable
private fun ExpandableIntroductionSection(
    introduction: String,
    onIntroductionLinkClick: (String) -> Unit,
) {
    if (introduction.isBlank()) return
    ExpandableRichText(
        text = translatedDescription(introduction),
        onLinkClick = onIntroductionLinkClick,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ActionSection(
    isFav: Boolean,
    hasOriginalComic: Boolean,
    onQuickCheckIn: () -> Unit,
    onOpenOriginalComic: (() -> Unit)?,
    onToggleFavorite: () -> Unit,
    onManageMyList: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onCopyShareText: () -> Unit,
    onOpenWebPage: () -> Unit,
    onOpenExternalPlayer: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VideoActionButton(
            iconRes = R.drawable.ic_baseline_check_circle_24,
            label = stringResource(R.string.quick_checkin),
            onClick = onQuickCheckIn,
        )
        if (hasOriginalComic && onOpenOriginalComic != null) {
            VideoActionButton(
                iconRes = R.drawable.ic_baseline_book,
                label = stringResource(R.string.original_comic),
                onClick = onOpenOriginalComic,
            )
        }
        VideoActionButton(
            iconRes = if (isFav) R.drawable.ic_baseline_favorite_24 else R.drawable.ic_baseline_favorite_border_24,
            label = if (isFav) stringResource(R.string.liked) else stringResource(R.string.add_to_fav),
            onClick = onToggleFavorite,
        )
        VideoActionButton(
            iconRes = R.drawable.baseline_format_list_bulleted_24,
            label = stringResource(R.string.add_to_playlist),
            onClick = onManageMyList,
        )
        VideoActionButton(
            iconRes = R.drawable.ic_baseline_download_24,
            label = stringResource(R.string.download),
            onClick = onDownload,
        )
        VideoActionButton(
            iconRes = R.drawable.ic_baseline_share_24,
            label = stringResource(R.string.share),
            onClick = onShare,
            onLongClick = onCopyShareText,
        )
        VideoActionButton(
            iconRes = R.drawable.ic_ext_link,
            label = stringResource(R.string.ext_player),
            onClick = onOpenExternalPlayer,
        )
        VideoActionButton(
            iconRes = R.drawable.ic_baseline_language_24,
            label = stringResource(R.string.jump_to_webpage),
            onClick = onOpenWebPage,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoActionButton(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .widthIn(min = 76.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TagsSection(
    tags: List<String>,
    onTagClick: (String) -> Unit,
) {
    TagChipGroup(
        tags = tags,
        collapsible = true,
        collapsedMaxLines = 2,
        modifier = Modifier.fillMaxWidth(),
        onTagClick = onTagClick,
    )
}

@Composable
private fun PlaylistSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .minimumInteractiveComponentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PawSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun PlaylistSection(
    playlist: HanimeVideo.Playlist,
    initialIndex: Int?,
    onOpenVideo: (HanimeInfo) -> Unit,
    onShowAllPlaylist: (() -> Unit)?,
    onPlaylistScrollChange: (Int) -> Unit,
) {
    val (_, itemsToShow) = rememberCardResponsiveWidth()
    val videos = remember(playlist.video) { playlist.video.distinctBy(HanimeInfo::videoCode) }
    val playingIndex = videos.indexOfFirst { it.isPlaying }
    val visibleItemCount = itemsToShow.toInt().coerceAtLeast(1)
    val centeredInitialIndex = if (playingIndex >= 0) {
        val centerOffset = (itemsToShow / 2f).toInt()
        val maxStartIndex = (videos.size - visibleItemCount).coerceAtLeast(0)
        (playingIndex - centerOffset).coerceIn(0, maxStartIndex)
    } else {
        0
    }
    val resolvedInitialIndex = (initialIndex ?: centeredInitialIndex)
        .coerceIn(0, videos.lastIndex.coerceAtLeast(0))
    val listState = remember(videos, resolvedInitialIndex) {
        LazyListState(firstVisibleItemIndex = resolvedInitialIndex)
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect(onPlaylistScrollChange)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = stringResource(R.string.series_video),
            subtitle = playlist.playlistName,
            actionText = if (onShowAllPlaylist != null) stringResource(R.string.more) else null,
            onActionClick = onShowAllPlaylist,
        )
        val (cardWidth, _) = rememberCardResponsiveWidth()
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(videos, key = { it.videoCode }) { item ->
                VideoCardItem(
                    modifier = Modifier.width(cardWidth),
                    videoItem = item,
                    isHorizontalCard = item.itemType == HanimeInfo.NORMAL,
                    isPlaying = item.isPlaying,
                    onClickVideosItem = { onOpenVideo(item) },
                    onLongClickVideosItem = { _, _ -> },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RelatedVideosSection(
    videos: List<HanimeInfo>,
    onOpenVideo: (HanimeInfo) -> Unit,
) {
    val contentFilter = rememberContentFilter()
    val visibleVideos = remember(videos, contentFilter) {
        videos.applyKeywordDisplayFilter(contentFilter)
    }
    if (visibleVideos.isEmpty()) return
    Column(
        verticalArrangement = Arrangement.spacedBy(SpacingNormal),
    ) {
        SectionHeader(title = stringResource(R.string.related_video))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isNormal = visibleVideos.firstOrNull()?.itemType == HanimeInfo.NORMAL
            val minCardWidth =
                if (isNormal) VideoNormalCardMinWidth else VideoSimplifiedCardMinWidth
            val spacing = SpacingNormal
            val columns = maxOf(2, ((maxWidth + spacing) / (minCardWidth + spacing)).toInt())
            val itemWidth = ((maxWidth - (spacing * (columns - 1))) / columns) - 0.5.dp
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = columns,
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                visibleVideos.forEach { item ->
                    VideoCardItem(
                        modifier = Modifier.width(itemWidth),
                        videoItem = item,
                        isHorizontalCard = item.itemType == HanimeInfo.NORMAL,
                        onClickVideosItem = { onOpenVideo(item) },
                        onLongClickVideosItem = { _, _ -> },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.padding(start = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                subtitle?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!actionText.isNullOrBlank() && onActionClick != null) {
                TextButton(onClick = onActionClick) {
                    Text(actionText)
                }
            }
        }
        HorizontalDivider()
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900, device = "id:pixel_tablet")
@Composable
private fun VideoIntroductionScreenPreview() {
    ComponentPreview {
        VideoIntroductionScreen(
            video = fakeVideoIntroduction,
            state = VideoLoadingState.Success(fakeVideoIntroduction),
            fromDownload = false,
            hideRelatedInIntro = false,
            shareText = "share text",
            playlistInitialIndex = 1,
            downloadPrompt = null,
            onRetry = {},
            onOpenVideo = {},
            onOpenArtist = {},
            onNavigateToSearch = {},
            onToggleSubscribe = {},
            onToggleFavorite = {},
            onRateVideo = {},
            onManageMyList = { _, _ -> },
            onQuickCheckIn = {},
            onPrepareDownload = {},
            onDismissDownloadPrompt = {},
            onConfirmDownloadPrompt = {},
            onRequestOpenOfficialDownloadPage = {},
            onRequestOpenDownloadPermissionSettings = {},
            onShare = {},
            onCopyShareText = {},
            onOpenWebPage = {},
            onOpenExternalPlayer = {},
            onOpenOriginalComic = {},
            onCopyText = {},
            onShowAllPlaylist = {},
            onPlaylistScrollChange = {},
            introFirstVisibleItemIndex = 0,
            introFirstVisibleItemScrollOffset = 0,
            onIntroductionScrollChange = { _, _ -> },
            onIntroductionLinkClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun VideoIntroductionScreenLoadingPreview() {
    ComponentPreview {
        VideoIntroductionScreen(
            video = null,
            state = VideoLoadingState.Loading,
            fromDownload = false,
            hideRelatedInIntro = false,
            shareText = "",
            playlistInitialIndex = 0,
            downloadPrompt = null,
            onRetry = {},
            onOpenVideo = {},
            onOpenArtist = {},
            onNavigateToSearch = {},
            onToggleSubscribe = {},
            onToggleFavorite = {},
            onRateVideo = {},
            onManageMyList = { _, _ -> },
            onQuickCheckIn = {},
            onPrepareDownload = {},
            onDismissDownloadPrompt = {},
            onConfirmDownloadPrompt = {},
            onRequestOpenOfficialDownloadPage = {},
            onRequestOpenDownloadPermissionSettings = {},
            onShare = {},
            onCopyShareText = {},
            onOpenWebPage = {},
            onOpenExternalPlayer = {},
            onOpenOriginalComic = null,
            onCopyText = {},
            onShowAllPlaylist = null,
            onPlaylistScrollChange = {},
            introFirstVisibleItemIndex = 0,
            introFirstVisibleItemScrollOffset = 0,
            onIntroductionScrollChange = { _, _ -> },
            onIntroductionLinkClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun VideoIntroductionScreenErrorPreview() {
    ComponentPreview {
        VideoIntroductionScreen(
            video = null,
            state = VideoLoadingState.Error(Throwable("network error")),
            fromDownload = false,
            hideRelatedInIntro = false,
            shareText = "",
            playlistInitialIndex = 0,
            downloadPrompt = null,
            onRetry = {},
            onOpenVideo = {},
            onOpenArtist = {},
            onNavigateToSearch = {},
            onToggleSubscribe = {},
            onToggleFavorite = {},
            onRateVideo = {},
            onManageMyList = { _, _ -> },
            onQuickCheckIn = {},
            onPrepareDownload = {},
            onDismissDownloadPrompt = {},
            onConfirmDownloadPrompt = {},
            onRequestOpenOfficialDownloadPage = {},
            onRequestOpenDownloadPermissionSettings = {},
            onShare = {},
            onCopyShareText = {},
            onOpenWebPage = {},
            onOpenExternalPlayer = {},
            onOpenOriginalComic = null,
            onCopyText = {},
            onShowAllPlaylist = null,
            onPlaylistScrollChange = {},
            introFirstVisibleItemIndex = 0,
            introFirstVisibleItemScrollOffset = 0,
            onIntroductionScrollChange = { _, _ -> },
            onIntroductionLinkClick = {},
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PlaylistBottomSheetHeader(
    playlistName: String?,
    videoCount: Int,
    selectionMode: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    autoPlayNext: Boolean,
    onAutoPlayNextChange: (Boolean) -> Unit,
    reverseSeriesOrder: Boolean,
    onReverseSeriesOrderChange: (Boolean) -> Unit,
    onToggleSelectAll: () -> Unit,
    onDownloadSelected: () -> Unit,
    onEnterSelectionMode: () -> Unit,
    onExitSelectionMode: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 标题和操作区域
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 标题
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedContent(
                    targetState = selectionMode,
                    transitionSpec = {
                        (fadeIn(tween(180)) +
                                slideInVertically { it / 4 }) togetherWith
                                (fadeOut(tween(120)) +
                                        slideOutVertically { -it / 4 })
                    },
                    label = "playlist_header_title",
                ) { selecting ->
                    Text(
                        text = if (selecting) {
                            stringResource(
                                R.string.batch_download_selected,
                                selectedCount,
                            )
                        } else {
                            stringResource(R.string.series_video)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                AnimatedVisibility(
                    visible = !selectionMode,
                    enter = fadeIn(tween(180)) +
                            scaleIn(
                                initialScale = 0.8f,
                                animationSpec = tween(180),
                            ),
                    exit = fadeOut(tween(100)) +
                            scaleOut(
                                targetScale = 0.8f,
                                animationSpec = tween(100),
                            ),
                ) {
                    Surface(
                        color = colors.secondaryContainer,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = videoCount.toString(),
                            modifier = Modifier.padding(
                                horizontal = 9.dp,
                                vertical = 3.dp,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSecondaryContainer,
                        )
                    }
                }
            }

            // 操作按钮
            AnimatedContent(
                targetState = selectionMode,
                transitionSpec = {
                    (fadeIn(tween(180)) +
                            scaleIn(
                                initialScale = 0.9f,
                                animationSpec = tween(180),
                            )) togetherWith
                            (fadeOut(tween(100)) +
                                    scaleOut(
                                        targetScale = 0.9f,
                                        animationSpec = tween(100),
                                    ))
                },
                label = "playlist_header_actions",
            ) { selecting ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (selecting) {
                        TextButton(
                            onClick = onToggleSelectAll,
                        ) {
                            Text(
                                text = stringResource(
                                    if (allSelected) {
                                        R.string.batch_download_deselect_all
                                    } else {
                                        R.string.select_all
                                    }
                                ),
                            )
                        }

                        FilledIconButton(
                            onClick = onDownloadSelected,
                            enabled = selectedCount > 0,
                        ) {
                            Icon(
                                painter = painterResource(
                                    R.drawable.ic_baseline_download_24,
                                ),
                                contentDescription = stringResource(
                                    R.string.batch_download,
                                ),
                            )
                        }

                        FilledTonalIconButton(
                            onClick = onExitSelectionMode,
                        ) {
                            Icon(
                                painter = painterResource(
                                    R.drawable.ic_baseline_close_24,
                                ),
                                contentDescription = stringResource(
                                    R.string.cancel,
                                ),
                            )
                        }
                    } else if (videoCount > 0) {
                        FilledTonalIconButton(
                            onClick = onEnterSelectionMode,
                        ) {
                            Icon(
                                painter = painterResource(
                                    R.drawable.ic_baseline_download_24,
                                ),
                                contentDescription = stringResource(
                                    R.string.batch_download,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // 播放列表名称
        Text(
            text = playlistName.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // 播放设置
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PlaylistSwitch(
                label = stringResource(R.string.reverse_series_order),
                checked = reverseSeriesOrder,
                onCheckedChange = onReverseSeriesOrderChange,
            )

            PlaylistSwitch(
                label = stringResource(R.string.auto_play_next),
                checked = autoPlayNext,
                onCheckedChange = onAutoPlayNextChange,
            )
        }
    }
}
