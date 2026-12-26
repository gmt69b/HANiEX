package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.runtime.Composable
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun xxxParodyHdHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.XXXPARODYHD,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                XXXParodyHDConstants.POPULAR.map { section ->
                    SiteHubEntry(
                        key = section.key,
                        title = section.title,
                        icon = Icons.Filled.Category,
                        onClick = {
                            navigator.navigateSafely(XXXParodyHDListRoute(section.title, section.path))
                        },
                    )
                },
            ),
        ),
    )
