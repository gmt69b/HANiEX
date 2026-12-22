package com.yenaly.han1meviewer.extensions

/** Category ids in display order. Names are in R.array.ext_category_names, in the same order. */
internal val EXTENSION_CATEGORIES = listOf(
    "feed", "gallery", "illustration", "doujin", "anime", "jav", "adult", "shortvideo", "aiDrama",
    "recording", "live", "asmr", "novel", "tavern", "onlineGame", "game", "other",
)

/** Missing and unknown categories are grouped under "other". */
internal fun categoryOf(source: ExtensionSource) =
    source.category.takeIf { it in EXTENSION_CATEGORIES } ?: "other"
