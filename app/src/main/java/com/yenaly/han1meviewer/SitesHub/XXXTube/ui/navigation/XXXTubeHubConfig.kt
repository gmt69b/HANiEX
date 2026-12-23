package com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun xxxTubeHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.XXXTUBE,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "models",
                        title = stringResource(R.string.xxxtube_models),
                        icon = Icons.Filled.People,
                        onClick = {
                            navigator.navigateSafely(XXXTubeEntityRoute(XXXTubeConstants.EntityKind.MODELS.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "categories",
                        title = stringResource(R.string.xxxtube_categories),
                        icon = Icons.Filled.Category,
                        onClick = {
                            navigator.navigateSafely(XXXTubeEntityRoute(XXXTubeConstants.EntityKind.CATEGORIES.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "top-rated",
                        title = "Top Rated",
                        icon = Icons.Filled.Star,
                        onClick = {
                            navigator.navigateSafely(XXXTubeListRoute("Top Rated", "/videos/?by=rating"))
                        },
                    ),
                    SiteHubEntry(
                        key = "longest",
                        title = "Longest",
                        icon = Icons.Filled.HighQuality,
                        onClick = {
                            navigator.navigateSafely(XXXTubeListRoute("Longest", "/videos/?by=duration"))
                        },
                    ),
                ),
            ),
        ),
    )
