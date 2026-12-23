package com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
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
fun camCapsHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.CAMCAPS,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "hd",
                        title = "HD Videos",
                        icon = Icons.Filled.NewReleases,
                        onClick = {
                            navigator.navigateSafely(CamCapsListRoute("HD Videos", "/videos/0dayporn"))
                        },
                    ),
                    SiteHubEntry(
                        key = "fans",
                        title = "Fans",
                        icon = Icons.Filled.Star,
                        onClick = {
                            navigator.navigateSafely(CamCapsListRoute("Fans", "/search/videos/onlyfans"))
                        },
                    ),
                    SiteHubEntry(
                        key = "categories",
                        title = stringResource(R.string.camcaps_categories),
                        icon = Icons.Filled.Category,
                        onClick = { navigator.navigateSafely(CamCapsCategoriesRoute) },
                    ),
                ),
            ),
        ),
    )
