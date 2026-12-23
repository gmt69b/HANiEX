package com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.album.BlinkgirlAlbumScreen
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.album.BlinkgirlPhotosScreen
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.browse.BlinkgirlBrowseScreen
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.history.BlinkgirlHistoryScreen
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.home.BlinkgirlHomeScreen
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.home.BlinkgirlTagScreen
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.search.BlinkgirlSearchScreen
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
object BlinkgirlHomeRoute : NavKey

@Serializable
object BlinkgirlSettingsHubRoute : NavKey

@Serializable
data class BlinkgirlSearchRoute(val query: String? = null) : NavKey

@Serializable
data class BlinkgirlAlbumRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
data class BlinkgirlPhotosRoute(val code: String) : NavKey

@Serializable
data class BlinkgirlTagRoute(val url: String, val title: String) : NavKey

@Serializable
object BlinkgirlBrowseRoute : NavKey

@Serializable
object BlinkgirlHistoryRoute : NavKey

@Composable
fun blinkgirlHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.BLINKGIRL,
        navigator = navigator,
        activity = activity,
    )

@Composable
fun BlinkgirlNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<BlinkgirlHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                BlinkgirlHomeScreen(
                    onNavigateToAlbum = { code -> navigator.navigateSafely(BlinkgirlAlbumRoute(code)) },
                    onNavigateToSearch = { q -> navigator.navigateSafely(BlinkgirlSearchRoute(q)) },
                    onNavigateToHistory = { navigator.navigateSafely(BlinkgirlHistoryRoute) },
                    onNavigateToBrowse = { navigator.navigateSafely(BlinkgirlBrowseRoute) },
                )
            }
        }

        screen<BlinkgirlSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<BlinkgirlSearchRoute> {
            val route = it
            BlinkgirlSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToAlbum = { code -> navigator.navigateSafely(BlinkgirlAlbumRoute(code)) },
            )
        }

        screen<BlinkgirlTagRoute> {
            val route = it
            BlinkgirlTagScreen(
                url = route.url,
                title = route.title,
                onBack = { navigator.goBack() },
                onNavigateToAlbum = { code -> navigator.navigateSafely(BlinkgirlAlbumRoute(code)) },
            )
        }

        screen<BlinkgirlBrowseRoute> {
            BlinkgirlBrowseScreen(
                onBack = { navigator.goBack() },
                onNavigateToCategory = { url, title -> navigator.navigateSafely(BlinkgirlTagRoute(url, title)) },
            )
        }

        screen<BlinkgirlAlbumRoute> {
            val route = it
            BlinkgirlAlbumScreen(
                code = route.videoCode,
                onBack = { navigator.goBack() },
                onNavigateToAlbum = { code -> navigator.navigateSafely(BlinkgirlAlbumRoute(code)) },
                onNavigateToCategory = { url, title -> navigator.navigateSafely(BlinkgirlTagRoute(url, title)) },
                onOpenPhotos = { navigator.navigateSafely(BlinkgirlPhotosRoute(route.videoCode)) },
            )
        }

        screen<BlinkgirlPhotosRoute> {
            val route = it
            BlinkgirlPhotosScreen(
                code = route.code,
                onBack = { navigator.goBack() },
            )
        }

        screen<BlinkgirlHistoryRoute> {
            BlinkgirlHistoryScreen(
                onNavigateToAlbum = { code -> navigator.navigateSafely(BlinkgirlAlbumRoute(code)) },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.BLINKGIRL,
            config = { blinkgirlHubConfig(navigator, activity) },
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
