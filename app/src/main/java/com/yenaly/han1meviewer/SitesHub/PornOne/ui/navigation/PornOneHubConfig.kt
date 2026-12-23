package com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation

import androidx.compose.material.icons.filled.PlayCircle
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.People
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun pornOneHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.PORNONE,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "models",
                        title = stringResource(R.string.pornone_models),
                        icon = Icons.Filled.People,
                        onClick = {
                            navigator.navigateSafely(PornOneEntityRoute(PornOneConstants.EntityKind.MODELS.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "categories",
                        title = stringResource(R.string.pornone_categories),
                        icon = Icons.Filled.Category,
                        onClick = {
                            navigator.navigateSafely(PornOneEntityRoute(PornOneConstants.EntityKind.CATEGORIES.key))
                        },
                    ),
                    SiteHubEntry(
                        key = "shorts",
                        title = stringResource(R.string.pornone_shorts),
                        icon = Icons.Filled.PlayCircle,
                        onClick = { navigator.navigateSafely(PornOneShortsRoute) },
                    ),
                ),
            ),
        ),
    )
