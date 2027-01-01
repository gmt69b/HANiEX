package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation

import com.yenaly.han1meviewer.ui.navigation.settings.SettingsRedirect
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator
import androidx.navigation3.runtime.entryProvider
import com.yenaly.han1meviewer.ui.navigation.NavigationState
import com.yenaly.han1meviewer.ui.navigation.SiteNavDisplay
import com.yenaly.han1meviewer.ui.navigation.screen
import com.yenaly.han1meviewer.ui.navigation.settings.globalSettingsEntries
import com.yenaly.han1meviewer.ui.screen.site.siteHubEntries

import com.yenaly.han1meviewer.ui.navigation.site.SiteProfileRoute
import com.yenaly.han1meviewer.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.history.HornySimpHistoryScreen
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.home.HornySimpHomeScreen
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.home.HornySimpListScreen
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.home.HornySimpModelsScreen
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.search.HornySimpSearchScreen
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.settings.HornySimpSettingsScreen
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.video.HornySimpVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object HornySimpHomeRoute : NavKey

@Serializable
object HornySimpSettingsHubRoute : NavKey

@Serializable
data class HornySimpSearchRoute(val query: String? = null) : NavKey

@Serializable
data class HornySimpVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object HornySimpHistoryRoute : NavKey

@Serializable
data class HornySimpListRoute(val title: String, val path: String) : NavKey

@Serializable
object HornySimpSettingsRoute : NavKey

@Serializable
object HornySimpModelsRoute : NavKey

@Composable
fun HornySimpNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<HornySimpHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                HornySimpHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(HornySimpVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(HornySimpSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(HornySimpHistoryRoute) },
                    onNavigateToList = { title, path ->
                        navigator.navigateSafely(HornySimpListRoute(title, path))
                    },
                )
            }
        }

        screen<HornySimpSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<HornySimpSettingsRoute> {
            HornySimpSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<HornySimpSearchRoute> {
            val route = it
            HornySimpSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(HornySimpVideoRoute(code))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(HornySimpListRoute(title, path))
                },
            )
        }

        screen<HornySimpVideoRoute> {
            val route = it
            HornySimpVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(HornySimpVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(HornySimpSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(HornySimpListRoute(title, path))
                },
            )
        }

        screen<HornySimpListRoute> {
            val route = it
            HornySimpListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(HornySimpListRoute(title, path))
                },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(HornySimpVideoRoute(code))
                },
            )
        }

        screen<HornySimpModelsRoute> {
            HornySimpModelsScreen(
                onBack = { navigator.goBack() },
                onNavigateToModel = { name, slug ->
                    navigator.navigateSafely(
                        HornySimpListRoute(name, HornySimpConstants.modelPath(slug))
                    )
                },
            )
        }

        screen<HornySimpHistoryRoute> {
            HornySimpHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(HornySimpVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.HORNYSIMP,
            config = { hornySimpHubConfig(navigator, activity) },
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
