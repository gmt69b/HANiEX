package com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.People
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun javDockHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.JAVDOCK,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "pornstars",
                        title = stringResource(R.string.javdock_pornstars),
                        icon = Icons.Filled.People,
                        onClick = {
                            navigator.navigateSafely(JavDockEntityRoute(JavDockConstants.EntityKind.PORNSTARS.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "studios",
                        title = stringResource(R.string.javdock_studios),
                        icon = Icons.Filled.Business,
                        onClick = {
                            navigator.navigateSafely(JavDockEntityRoute(JavDockConstants.EntityKind.STUDIOS.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "categories",
                        title = stringResource(R.string.javdock_categories),
                        icon = Icons.Filled.Category,
                        onClick = {
                            navigator.navigateSafely(JavDockEntityRoute(JavDockConstants.EntityKind.CATEGORIES.key))
                        },
                    ),
                ),
            ),
        ),
    )
