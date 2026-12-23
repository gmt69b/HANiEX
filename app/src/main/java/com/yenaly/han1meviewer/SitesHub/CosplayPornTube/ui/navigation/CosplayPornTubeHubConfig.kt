package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun cosplayPornTubeHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig {
    fun entries(
        prefix: String,
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        pages: List<CosplayPornTubeConstants.BrowsePage>,
    ) = pages.map { page ->
        SiteHubEntry(
            key = "$prefix-${page.path}",
            title = page.title,
            icon = icon,
            onClick = {
                navigator.navigateSafely(CosplayPornTubeListRoute(page.title, page.path))
            },
        )
    }

    return standardSiteHubConfig(
        site = SiteType.COSPLAYPORNTUBE,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection("Categories", entries("category", Icons.Filled.Category, CosplayPornTubeConstants.CATEGORY_PAGES)),
            SiteHubSection("Media", entries("media", Icons.Filled.Movie, CosplayPornTubeConstants.MEDIA_PAGES)),
            SiteHubSection("Characters", entries("character", Icons.Filled.Person, CosplayPornTubeConstants.CHARACTER_PAGES)),
            SiteHubSection("Tags", entries("tag", Icons.Filled.LocalOffer, CosplayPornTubeConstants.TAG_PAGES)),
        ),
    )
}
