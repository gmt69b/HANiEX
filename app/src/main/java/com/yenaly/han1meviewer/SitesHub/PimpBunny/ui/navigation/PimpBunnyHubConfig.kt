package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.People
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.Composable
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun pimpBunnyHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.PIMPBUNNY,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "models",
                        title = stringResource(R.string.pimpbunny_models),
                        icon = Icons.Filled.People,
                        onClick = {
                            navigator.navigateSafely(PimpBunnyEntityRoute("MODELS"))
                        },
                    ),
                    SiteHubEntry(
                        key = "categories",
                        title = stringResource(R.string.pimpbunny_categories),
                        icon = Icons.Filled.Category,
                        onClick = {
                            navigator.navigateSafely(PimpBunnyEntityRoute("CATEGORIES"))
                        },
                    ),
                    SiteHubEntry(
                        key = "latest",
                        title = "Latest",
                        icon = Icons.Filled.Movie,
                        onClick = {
                            navigator.navigateSafely(PimpBunnyListRoute("Latest", "/videos/"))
                        },
                    ),
                    SiteHubEntry(
                        key = "viewed",
                        title = "Most Viewed",
                        icon = Icons.Filled.Whatshot,
                        onClick = {
                            navigator.navigateSafely(PimpBunnyListRoute("Most Viewed", "/videos/?sort_by=video_viewed"))
                        },
                    ),
                    SiteHubEntry(
                        key = "rated",
                        title = "Best Rated",
                        icon = Icons.Filled.Star,
                        onClick = {
                            navigator.navigateSafely(PimpBunnyListRoute("Best Rated", "/videos/?sort_by=rating"))
                        },
                    ),
                ),
            ),
        ),
    )
