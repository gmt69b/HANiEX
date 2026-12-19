package com.yenaly.han1meviewer.SitesHub.MissAV.ui.history

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.SingletonImageLoader
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.sites.SiteRegistry
import com.yenaly.han1meviewer.ui.component.SiteHistoryScreen

/** MissAV uses the shared video history screen, like every other video site. */
@Composable
fun MissAvHistoryScreen(
    onNavigateToVideo: (String, String) -> Unit,
    onBack: () -> Unit = {},
    viewModel: MissAvHistoryViewModel = hiltViewModel(),
) {
    SiteHistoryScreen(
        site = SiteType.MISSAV,
        entries = viewModel.entries,
        emptyHint = R.string.watch_history_empty_title,
        imageLoader = { ctx ->
            SiteRegistry.imageLoader(SiteType.MISSAV, ctx) ?: SingletonImageLoader.get(ctx)
        },
        onDeleteAll = { viewModel.deleteAllNow() },
        onDelete = { viewModel.deleteOneNow(it) },
        onNavigateToVideo = { code -> onNavigateToVideo(code, "/en/$code") },
        onBack = onBack,
    )
}
