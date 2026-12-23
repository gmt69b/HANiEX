package com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.People
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun xfetishHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.XFETISH,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "actors",
                        title = stringResource(R.string.xfetish_models),
                        icon = Icons.Filled.People,
                        onClick = {
                            navigator.navigateSafely(XFetishEntityRoute(XFetishConstants.EntityKind.MODELS.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "albums",
                        title = stringResource(R.string.xfetish_albums),
                        icon = Icons.Filled.PhotoLibrary,
                        onClick = {
                            navigator.navigateSafely(XFetishEntityRoute(XFetishConstants.EntityKind.ALBUMS.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "latest",
                        title = "Latest",
                        icon = Icons.Filled.Movie,
                        onClick = {
                            navigator.navigateSafely(XFetishListRoute("Latest", "/video/"))
                        },
                    ),
                    SiteHubEntry(
                        key = "longest",
                        title = "Longest",
                        icon = Icons.Filled.HighQuality,
                        onClick = {
                            navigator.navigateSafely(XFetishListRoute("Longest", "/free/?by=duration"))
                        },
                    ),
                ),
            ),
        ),
    )
