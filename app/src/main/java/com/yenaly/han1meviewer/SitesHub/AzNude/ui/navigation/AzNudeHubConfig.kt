package com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun azNudeHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.AZNUDE,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "trending",
                        title = "Trending celebs",
                        icon = Icons.Filled.Whatshot,
                        onClick = {
                            navigator.navigateSafely(
                                AzNudeListRoute("Trending celebs", "/browse/celebs/trending")
                            )
                        },
                    ),
                    SiteHubEntry(
                        key = "popular",
                        title = "Popular celebs",
                        icon = Icons.Filled.People,
                        onClick = {
                            navigator.navigateSafely(
                                AzNudeListRoute("Popular celebs", "/browse/celebs/popular/days")
                            )
                        },
                    ),
                    SiteHubEntry(
                        key = "videos",
                        title = "Latest videos",
                        icon = Icons.Filled.NewReleases,
                        onClick = {
                            navigator.navigateSafely(
                                AzNudeListRoute("Latest videos", "/browse/videos/recent")
                            )
                        },
                    ),
                    SiteHubEntry(
                        key = "movies",
                        title = "Movies",
                        icon = Icons.Filled.Movie,
                        onClick = {
                            navigator.navigateSafely(
                                AzNudeListRoute("Movies", "/browse/movies/updated")
                            )
                        },
                    ),
                    SiteHubEntry(
                        key = "playlists",
                        title = "Daily playlists",
                        icon = Icons.Filled.VideoLibrary,
                        onClick = {
                            navigator.navigateSafely(
                                AzNudeListRoute("Daily playlists", "/browse/playlists/recent")
                            )
                        },
                    ),
                    SiteHubEntry(
                        key = "categories",
                        title = stringResource(R.string.aznude_categories),
                        icon = Icons.Filled.Category,
                        onClick = { navigator.navigateSafely(AzNudeCategoriesRoute) },
                    ),
                ),
            ),
        ),
    )
