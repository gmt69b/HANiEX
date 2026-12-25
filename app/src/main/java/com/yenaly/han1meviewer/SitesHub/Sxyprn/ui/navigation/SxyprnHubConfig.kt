package com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.Composable
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun sxyprnHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.SXYPRN,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                SxyprnConstants.POPULAR.map { section ->
                    SiteHubEntry(
                        key = section.key,
                        title = section.title,
                        icon = Icons.Filled.Whatshot,
                        onClick = {
                            navigator.navigateSafely(SxyprnListRoute(section.title, section.path))
                        },
                    )
                },
            ),
        ),
    )
