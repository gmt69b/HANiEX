package com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun perverZijaHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.PERVERZIJA,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "latest",
                        title = "Latest",
                        icon = Icons.Filled.NewReleases,
                        onClick = {
                            navigator.navigateSafely(PerverZijaListRoute("Latest", ""))
                        },
                    ),
                    SiteHubEntry(
                        key = "trending",
                        title = "Trending",
                        icon = Icons.Filled.Star,
                        onClick = {
                            navigator.navigateSafely(PerverZijaListRoute("Trending", "/trending"))
                        },
                    ),
                    SiteHubEntry(
                        key = "top-studios",
                        title = "Top Studios",
                        icon = Icons.Filled.Movie,
                        onClick = {
                            navigator.navigateSafely(PerverZijaListRoute("Top Studios", "/trending/top-studios"))
                        },
                    ),
                    SiteHubEntry(
                        key = "popular",
                        title = "Most Popular",
                        icon = Icons.Filled.Visibility,
                        onClick = {
                            navigator.navigateSafely(PerverZijaListRoute("Most Popular", "/studio?orderby=view"))
                        },
                    ),
                    SiteHubEntry(
                        key = "featured",
                        title = "Featured",
                        icon = Icons.Filled.Star,
                        onClick = {
                            navigator.navigateSafely(PerverZijaListRoute("Featured", "/featured-scenes"))
                        },
                    ),
                    SiteHubEntry(
                        key = "scenes",
                        title = "Scenes",
                        icon = Icons.Filled.Movie,
                        onClick = {
                            navigator.navigateSafely(PerverZijaListRoute("Scenes", "/studio"))
                        },
                    ),
                    SiteHubEntry(
                        key = "4k",
                        title = "4K Quality",
                        icon = Icons.Filled.Visibility,
                        onClick = {
                            navigator.navigateSafely(PerverZijaListRoute("4K Quality", "/tag/4k-quality"))
                        },
                    ),
                    SiteHubEntry(
                        key = "vr",
                        title = "VR",
                        icon = Icons.Filled.Visibility,
                        onClick = {
                            navigator.navigateSafely(PerverZijaListRoute("VR", "/vr"))
                        },
                    ),
                    SiteHubEntry(
                        key = "full-movie",
                        title = "Full Movies",
                        icon = Icons.Filled.Movie,
                        onClick = {
                            navigator.navigateSafely(PerverZijaListRoute("Full Movies", "/full-movie"))
                        },
                    ),
                    SiteHubEntry(
                        key = "subtitled",
                        title = "Subtitled",
                        icon = Icons.Filled.Subtitles,
                        onClick = {
                            navigator.navigateSafely(PerverZijaListRoute("Subtitled", "/tag/subtitles"))
                        },
                    ),
                    SiteHubEntry(
                        key = "studios",
                        title = stringResource(R.string.perverzija_studios),
                        icon = Icons.Filled.Language,
                        onClick = {
                            navigator.navigateSafely(PerverZijaBrowseRoute(PerverZijaConstants.EntityKind.STUDIOS.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "stars",
                        title = stringResource(R.string.perverzija_stars),
                        icon = Icons.Filled.People,
                        onClick = {
                            navigator.navigateSafely(PerverZijaBrowseRoute(PerverZijaConstants.EntityKind.STARS.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "tags",
                        title = stringResource(R.string.perverzija_tags),
                        icon = Icons.Filled.Category,
                        onClick = {
                            navigator.navigateSafely(PerverZijaBrowseRoute(PerverZijaConstants.EntityKind.TAGS.key))
                        },
                    ),
                ),
            ),
        ),
    )
