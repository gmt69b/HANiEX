package com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Star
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
fun candidShinyHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.CANDIDSHINY,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "best",
                        title = "Best",
                        icon = Icons.Filled.Star,
                        onClick = {
                            navigator.navigateSafely(CandidShinyListRoute("Best", "/best/"))
                        },
                    ),
                    SiteHubEntry(
                        key = "new",
                        title = "New",
                        icon = Icons.Filled.NewReleases,
                        onClick = {
                            navigator.navigateSafely(CandidShinyListRoute("New", "/new/"))
                        },
                    ),
                    SiteHubEntry(
                        key = "shorts",
                        title = "Shorts",
                        icon = Icons.Filled.Movie,
                        onClick = {
                            navigator.navigateSafely(CandidShinyListRoute("Shorts", "/shorts/"))
                        },
                    ),
                    SiteHubEntry(
                        key = "categories",
                        title = stringResource(R.string.candidshiny_categories),
                        icon = Icons.Filled.Category,
                        onClick = { navigator.navigateSafely(CandidShinyCategoriesRoute) },
                    ),
                ),
            ),
        ),
    )
