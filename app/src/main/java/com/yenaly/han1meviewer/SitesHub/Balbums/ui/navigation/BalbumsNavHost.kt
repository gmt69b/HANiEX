package com.yenaly.han1meviewer.SitesHub.Balbums.ui.navigation

import com.yenaly.han1meviewer.ui.navigation.settings.SettingsRedirect
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator
import androidx.navigation3.runtime.entryProvider
import com.yenaly.han1meviewer.ui.navigation.NavigationState
import com.yenaly.han1meviewer.ui.navigation.SiteNavDisplay
import com.yenaly.han1meviewer.ui.navigation.screen
import com.yenaly.han1meviewer.ui.navigation.settings.globalSettingsEntries
import com.yenaly.han1meviewer.ui.screen.site.siteHubEntries

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsConstants
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.album.BalbumsAlbumScreen
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.album.BalbumsFileScreen
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.history.BalbumsHistoryScreen
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.home.BalbumsHomeScreen
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.search.BalbumsSearchScreen
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.site.SiteProfileRoute
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object BalbumsHomeRoute : NavKey

@Serializable
object BalbumsSettingsHubRoute : NavKey

@Serializable
data class BalbumsSearchRoute(val query: String? = null) : NavKey

@Serializable
data class BalbumsAlbumRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
data class BalbumsFileRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object BalbumsHistoryRoute : NavKey

@Composable
fun balbumsHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.BALBUMS,
        navigator = navigator,
        activity = activity,
    )

@Composable
fun BalbumsNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val openItem: (String) -> Unit = { code ->
        navigator.navigateSafely(
            if (BalbumsConstants.isFileCode(code)) BalbumsFileRoute(code) else BalbumsAlbumRoute(code)
        )
    }

    val entryProvider = entryProvider<NavKey> {
        screen<BalbumsHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                BalbumsHomeScreen(
                    onNavigateToItem = openItem,
                    onNavigateToSearch = { q -> navigator.navigateSafely(BalbumsSearchRoute(q)) },
                    onNavigateToHistory = { navigator.navigateSafely(BalbumsHistoryRoute) },
                )
            }
        }

        screen<BalbumsSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<BalbumsSearchRoute> {
            val route = it
            BalbumsSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToItem = openItem,
            )
        }

        screen<BalbumsAlbumRoute> {
            val route = it
            BalbumsAlbumScreen(
                code = route.videoCode,
                onBack = { navigator.goBack() },
                onOpenFile = openItem,
            )
        }

        screen<BalbumsFileRoute> {
            val route = it
            BalbumsFileScreen(
                code = route.videoCode,
                onBack = { navigator.goBack() },
                onOpenAlbum = openItem,
            )
        }

        screen<BalbumsHistoryRoute> {
            BalbumsHistoryScreen(
                onNavigateToItem = openItem,
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.BALBUMS,
            config = { balbumsHubConfig(navigator, activity) },
        )

        globalSettingsEntries(
            activity = activity,
            navigator = navigator,
            homeFallback = SiteProfileRoute,
        )
    }

    SiteNavDisplay(
        navigator = navigator,
        navigationState = navigationState,
        entryProvider = entryProvider,
        modifier = modifier,
    )
}
