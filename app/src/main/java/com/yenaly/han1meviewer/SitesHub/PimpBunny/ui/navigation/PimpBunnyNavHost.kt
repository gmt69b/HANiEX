package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation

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
import androidx.compose.runtime.CompositionLocalProvider
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.entities.PimpBunnyEntityScreen
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home.LocalPimpBunnyModelOpener
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.account.PimpBunnyAccountScreen
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.history.PimpBunnyHistoryScreen
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home.PimpBunnyHomeScreen
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home.PimpBunnyListScreen
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.search.PimpBunnySearchScreen
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.settings.PimpBunnySettingsScreen
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.video.PimpBunnyVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object PimpBunnyHomeRoute : NavKey

@Serializable
object PimpBunnySettingsHubRoute : NavKey

@Serializable
data class PimpBunnySearchRoute(val query: String? = null) : NavKey

@Serializable
data class PimpBunnyVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object PimpBunnyHistoryRoute : NavKey

@Serializable
data class PimpBunnyEntityRoute(val kind: String) : NavKey

@Serializable
data class PimpBunnyListRoute(val title: String, val path: String) : NavKey

@Serializable
object PimpBunnySettingsRoute : NavKey

@Serializable
object PimpBunnyAccountRoute : NavKey

@Composable
fun PimpBunnyNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<PimpBunnyHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                PimpBunnyHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(PimpBunnyVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(PimpBunnySearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(PimpBunnyHistoryRoute) },
                    onNavigateToEntities = { kind ->
                        navigator.navigateSafely(PimpBunnyEntityRoute(kind.name))
                    },
                )
            }
        }

        screen<PimpBunnySettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<PimpBunnySettingsRoute> {
            PimpBunnySettingsScreen(onBack = { navigator.goBack() })
        }

        screen<PimpBunnyAccountRoute> {
            PimpBunnyAccountScreen(
                onBack = { navigator.goBack() },
                onOpenModel = { title, path -> navigator.navigateSafely(PimpBunnyListRoute(title, path)) },
            )
        }

        screen<PimpBunnySearchRoute> {
            val route = it
            PimpBunnySearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PimpBunnyVideoRoute(code))
                },
            )
        }

        screen<PimpBunnyEntityRoute> {
            val route = it
            PimpBunnyEntityScreen(
                kind = PimpBunnyConstants.EntityKind.fromKey(route.kind),
                onBack = { navigator.goBack() },
                onOpen = { entity ->
                    navigator.navigateSafely(PimpBunnyListRoute(entity.title, entity.listingPath))
                },
            )
        }

        screen<PimpBunnyVideoRoute> {
            val route = it
            PimpBunnyVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onSignIn = { navigator.navigateSafely(PimpBunnyAccountRoute) },
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PimpBunnyVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(PimpBunnySearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(PimpBunnyListRoute(title, path))
                },
            )
        }

        screen<PimpBunnyListRoute> {
            val route = it
            PimpBunnyListScreen(
                title = route.title,
                path = route.path,
                onSignIn = { navigator.navigateSafely(PimpBunnyAccountRoute) },
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PimpBunnyVideoRoute(code))
                },
            )
        }

        screen<PimpBunnyHistoryRoute> {
            PimpBunnyHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PimpBunnyVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.PIMPBUNNY,
            config = { pimpBunnyHubConfig(navigator, activity) },
        )

        globalSettingsEntries(
            activity = activity,
            navigator = navigator,
            homeFallback = SiteProfileRoute,
        )
    }

    CompositionLocalProvider(
        LocalPimpBunnyModelOpener provides { title, path ->
            navigator.navigateSafely(PimpBunnyListRoute(title, path))
        },
    ) {
        SiteNavDisplay(
            navigator = navigator,
            navigationState = navigationState,
            entryProvider = entryProvider,
            modifier = modifier,
        )
    }
}
