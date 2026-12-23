package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.LocalOffer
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
fun bestBondageVideosHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig =
    standardSiteHubConfig(
        site = SiteType.BESTBONDAGEVIDEOS,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                null,
                listOf(
                    SiteHubEntry(
                        key = "bondage",
                        title = "Bondage",
                        icon = Icons.Filled.Category,
                        onClick = {
                            navigator.navigateSafely(BestBondageVideosListRoute("Bondage", "/category/bondage"))
                        },
                    ),
                    SiteHubEntry(
                        key = "bondage-sex",
                        title = "Bondage Sex",
                        icon = Icons.Filled.Category,
                        onClick = {
                            navigator.navigateSafely(
                                BestBondageVideosListRoute("Bondage Sex", "/category/bondage-sex-2")
                            )
                        },
                    ),
                    SiteHubEntry(
                        key = "tags",
                        title = stringResource(R.string.bestbondagevideos_tags_title),
                        icon = Icons.Filled.LocalOffer,
                        onClick = { navigator.navigateSafely(BestBondageVideosTagsRoute) },
                    ),
                ),
            ),
        ),
    )
