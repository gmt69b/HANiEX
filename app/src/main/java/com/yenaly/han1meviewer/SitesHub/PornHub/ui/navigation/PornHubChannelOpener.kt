package com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Opens a channel / performer page from anywhere inside the PornHub screens (name, profile path).
 * Provided by [PornHubNavHost]; null outside of it, in which case card channel names are plain text.
 */
val LocalPornHubChannelOpener = staticCompositionLocalOf<((String, String) -> Unit)?> { null }
