package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun strawberryFieldsHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.STRAWBERRYFIELDS,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                title = null,
                entries = listOf(
                    pageEntry(navigator, StrawberryFieldsConstants.SECTION_TRENDING_SETS, R.string.strawberryfields_drawer_trending_sets, R.string.strawberryfields_pages_trending_sets_desc, Icons.Filled.Whatshot),
                    pageEntry(navigator, StrawberryFieldsConstants.SECTION_TRENDING_VIDEOS, R.string.strawberryfields_drawer_trending_videos, R.string.strawberryfields_pages_trending_videos_desc, Icons.Filled.Today),
                    pageEntry(navigator, StrawberryFieldsConstants.SECTION_TOP_SETS, R.string.strawberryfields_drawer_top_sets, R.string.strawberryfields_pages_top_sets_desc, Icons.Filled.Star),
                    pageEntry(navigator, StrawberryFieldsConstants.SECTION_TOP_VIDEOS, R.string.strawberryfields_drawer_top_videos, R.string.strawberryfields_pages_top_videos_desc, Icons.Filled.DateRange),
                    pageEntry(navigator, StrawberryFieldsConstants.SECTION_MODELS, R.string.strawberryfields_drawer_models, R.string.strawberryfields_pages_models_desc, Icons.Filled.Category),
                    pageEntry(navigator, StrawberryFieldsConstants.SECTION_TOP_MODELS, R.string.strawberryfields_drawer_top_models, R.string.strawberryfields_pages_top_models_desc, Icons.Filled.Search),
                ),
            ),
        ),
    )

@Composable
private fun pageEntry(
    navigator: Navigator,
    section: StrawberryFieldsConstants.Section,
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
            StrawberryFieldsListRoute(section.path, section.title),
        )
    },
)
