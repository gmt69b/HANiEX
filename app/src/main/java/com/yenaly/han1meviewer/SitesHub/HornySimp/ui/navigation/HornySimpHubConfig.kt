package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun hornySimpHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.HORNYSIMP,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "leaked-clips",
                        title = "Latest Leaks",
                        icon = Icons.Filled.Star,
                        onClick = {
                            navigator.navigateSafely(HornySimpListRoute("Latest Leaks", "/leaked-clips"))
                        },
                    ),
                    SiteHubEntry(
                        key = "hd-porns",
                        title = "HD Porn",
                        icon = Icons.Filled.HighQuality,
                        onClick = {
                            navigator.navigateSafely(HornySimpListRoute("HD Porn", "/hd-porns"))
                        },
                    ),
                    SiteHubEntry(
                        key = "jav",
                        title = "JAV",
                        icon = Icons.Filled.Language,
                        onClick = {
                            navigator.navigateSafely(HornySimpListRoute("JAV", "/jav"))
                        },
                    ),
                    SiteHubEntry(
                        key = "trending",
                        title = "Trending",
                        icon = Icons.Filled.LocalFireDepartment,
                        onClick = {
                            navigator.navigateSafely(HornySimpListRoute("Trending", "/trending"))
                        },
                    ),
                    SiteHubEntry(
                        key = "models",
                        title = stringResource(R.string.hornysimp_models_title),
                        icon = Icons.Filled.Group,
                        onClick = { navigator.navigateSafely(HornySimpModelsRoute) },
                    ),
                ),
            ),
        ),
    )
