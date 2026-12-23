package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun cosplayboobsHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.COSPLAYBOOBS,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                title = null,
                entries = listOf(
                    pageEntry(navigator, CosplayboobsConstants.SECTION_TOP, R.string.cosplayboobs_drawer_top, R.string.cosplayboobs_pages_top_desc, Icons.Filled.Whatshot),
                    pageEntry(navigator, CosplayboobsConstants.SECTION_VIDEOS, R.string.cosplayboobs_drawer_videos, R.string.cosplayboobs_pages_videos_desc, Icons.Filled.PlayArrow),
                    pageEntry(navigator, CosplayboobsConstants.SECTION_EXPLORE, R.string.cosplayboobs_drawer_explore, R.string.cosplayboobs_pages_explore_desc, Icons.Filled.Category),
                ),
            ),
        ),
    )

@Composable
private fun pageEntry(
    navigator: Navigator,
    section: CosplayboobsConstants.Section,
    @androidx.annotation.StringRes titleRes: Int,
    @androidx.annotation.StringRes descRes: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
): SiteHubEntry = SiteHubEntry(
    key = section.key,
    title = stringResource(titleRes),
    subtitle = stringResource(descRes),
    icon = icon,
    onClick = {
        navigator.navigateSafely(
            CosplayboobsListRoute(section.path, section.title, section.collectTerms),
        )
    },
)
