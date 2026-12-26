package com.yenaly.han1meviewer.SitesHub.Hanime1.ui.navigation.main

import com.yenaly.han1meviewer.logic.filter.SpecialFollowStore
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.getHanimeShareText
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.SubscriptionScreen
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel.MySubscriptionsViewModel
import com.yenaly.han1meviewer.util.copyTextToClipboard

@Composable
fun SubscriptionRouteScreen(
    onBack: () -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToVideo: (String) -> Unit,
) {
    val viewModel: MySubscriptionsViewModel = hiltViewModel()
    val copied = stringResource(R.string.copy_to_clipboard)
    val pinned = stringResource(R.string.special_follow_added)
    val unpinned = stringResource(R.string.special_follow_removed)
    SubscriptionScreen(
        navigateBack = onBack,
        viewModel = viewModel,
        onClickArtist = { onNavigateToSearch(it) },
        onToggleSpecialFollow = { artistName ->
            if (SpecialFollowStore.toggle(artistName)) {
                GlobalToasts.show(pinned, level = GlobalToasts.ToastLevel.SUCCESS)
            } else {
                GlobalToasts.show(unpinned, level = GlobalToasts.ToastLevel.INFO)
            }
        },
        onClickVideosItem = onNavigateToVideo,
        onLongClickVideosItem = { videoCode, title ->
            copyTextToClipboard(getHanimeShareText(title, videoCode))
            GlobalToasts.show(copied, level = GlobalToasts.ToastLevel.INFO)
        },
    )
}
