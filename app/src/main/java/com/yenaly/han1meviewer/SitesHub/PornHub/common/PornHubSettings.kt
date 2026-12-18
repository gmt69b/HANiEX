package com.yenaly.han1meviewer.SitesHub.PornHub.common

import com.yenaly.han1meviewer.logic.prefs.SettingsStore

object PornHubSettings {

    private const val KEY_SECTION_ORDER = "pornhub_section_order"
    private const val KEY_SECTION_HIDDEN = "pornhub_sections_hidden"
    private const val KEY_COUNTRY = "pornhub_country"

    private val sp get() = SettingsStore.preferences

    private fun readList(key: String): List<String> =
        sp.getString(key, null).orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    var sectionOrder: List<String>
        get() {
            val all = PornHubConstants.SECTIONS.map { it.key }
            val saved = readList(KEY_SECTION_ORDER).filter { it in all }.distinct()
            return saved + all.filter { it !in saved }
        }
        set(value) {
            sp.edit().putString(KEY_SECTION_ORDER, value.joinToString(",")).apply()
        }

    var hiddenSections: Set<String>
        get() = readList(KEY_SECTION_HIDDEN).toSet()
        set(value) {
            sp.edit().putString(KEY_SECTION_HIDDEN, value.joinToString(",")).apply()
        }

    fun visibleSections(): List<PornHubConstants.Section> {
        val byKey = PornHubConstants.SECTIONS.associateBy { it.key }
        val ordered = sectionOrder.mapNotNull { byKey[it] }
        val hidden = hiddenSections
        return ordered.filter { it.key !in hidden }.ifEmpty { ordered }
    }

    /** Region for the Hottest feed: blank = automatic, `world` = worldwide, otherwise a 2-letter code. */
    var country: String
        get() = sp.getString(KEY_COUNTRY, null).orEmpty()
        set(value) {
            sp.edit().putString(KEY_COUNTRY, value).apply()
        }

    fun resetToDefaults() {
        sp.edit().remove(KEY_SECTION_ORDER).remove(KEY_SECTION_HIDDEN).remove(KEY_COUNTRY).apply()
    }
}
