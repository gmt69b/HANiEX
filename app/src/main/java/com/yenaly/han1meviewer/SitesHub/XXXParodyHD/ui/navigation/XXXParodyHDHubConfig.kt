package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

private fun pageIcon(key: String): ImageVector = when (key) {
    "movies" -> Icons.Filled.Movie
    "gay" -> Icons.Filled.Category
    "jav-censored", "jav-uncensored" -> Icons.Filled.Language
    "most-viewed" -> Icons.Filled.Visibility
    "most-rating" -> Icons.Filled.Star
    "long" -> Icons.Filled.Timer
    "random" -> Icons.Filled.Shuffle
    "studios" -> Icons.Filled.Business
    "genres" -> Icons.Filled.LocalOffer
    "directors" -> Icons.Filled.Person
    "pornstars" -> Icons.Filled.People
    "years" -> Icons.Filled.CalendarMonth
    "a-z" -> Icons.Filled.GridView
    else -> Icons.Filled.Category
}

@Composable
fun xxxParodyHdHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig {
    fun entries(sections: List<XXXParodyHDConstants.Section>) = sections.map { section ->
        SiteHubEntry(
            key = section.key,
            title = section.title,
            icon = pageIcon(section.key),
            onClick = {
                val route = if (XXXParodyHDConstants.isTermsPath(section.path)) {
                    XXXParodyHDTermsRoute(section.title, section.path)
                } else {
                    XXXParodyHDListRoute(section.title, section.path)
                }
                navigator.navigateSafely(route)
            },
        )
    }

    return standardSiteHubConfig(
        site = SiteType.XXXPARODYHD,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                stringResource(R.string.xxxparodyhd_pages_browse),
                entries(XXXParodyHDConstants.BROWSE_PAGES),
            ),
            SiteHubSection(
                stringResource(R.string.xxxparodyhd_pages_indexes),
                entries(XXXParodyHDConstants.INDEX_PAGES),
            ),
        ),
    )
}
