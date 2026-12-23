package com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun thotvidHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.THOTVID,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "actors",
                        title = stringResource(R.string.thotvid_models),
                        icon = Icons.Filled.People,
                        onClick = {
                            navigator.navigateSafely(ThotvidEntityRoute(ThotvidConstants.EntityKind.MODELS.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "categories",
                        title = stringResource(R.string.thotvid_categories),
                        icon = Icons.Filled.Category,
                        onClick = {
                            navigator.navigateSafely(ThotvidEntityRoute(ThotvidConstants.EntityKind.CATEGORIES.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "most-viewed",
                        title = "Most Viewed",
                        icon = Icons.Filled.Star,
                        onClick = {
                            navigator.navigateSafely(ThotvidListRoute("Most Viewed", "/?filter=most-viewed"))
                        },
                    ),
                    SiteHubEntry(
                        key = "longest",
                        title = "Longest",
                        icon = Icons.Filled.HighQuality,
                        onClick = {
                            navigator.navigateSafely(ThotvidListRoute("Longest", "/?filter=longest"))
                        },
                    ),
                ),
            ),
        ),
    )
