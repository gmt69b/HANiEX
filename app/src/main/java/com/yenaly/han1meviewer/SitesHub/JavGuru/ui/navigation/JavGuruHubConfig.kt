package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

private fun indexIcon(key: String): ImageVector = when (key) {
    "tags-top", "tags-all" -> Icons.Filled.LocalOffer
    "actress" -> Icons.Filled.Person
    "actor" -> Icons.Filled.People
    "studio", "maker" -> Icons.Filled.Business
    "series" -> Icons.Filled.Movie
    else -> Icons.Filled.Category
}

@Composable
fun javGuruHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig {
    val pages = buildList {
        add(
            SiteHubEntry(
                key = "filter",
                title = "Filter",
                icon = Icons.Filled.FilterList,
                onClick = {
                    navigator.navigateSafely(JavGuruListRoute("Filter", "path", "/category/jav"))
                },
            )
        )
        JavGuruConstants.INDEXES.forEach { index ->
            add(
                SiteHubEntry(
                    key = "index-${index.key}",
                    title = index.title,
                    icon = indexIcon(index.key),
                    onClick = {
                        navigator.navigateSafely(JavGuruIndexRoute(index.title, index.path, index.type))
                    },
                )
            )
        }
    }
    return standardSiteHubConfig(
        site = SiteType.JAVGURU,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(SiteHubSection(null, pages)),
    )
}
