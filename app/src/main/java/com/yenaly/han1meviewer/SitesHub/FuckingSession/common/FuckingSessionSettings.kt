package com.yenaly.han1meviewer.SitesHub.FuckingSession.common

import com.yenaly.han1meviewer.logic.prefs.SettingsStore

object FuckingSessionSettings {

    private const val KEY_SECTION_ORDER = "fuckingsession_section_order"
    private const val KEY_SECTION_HIDDEN = "fuckingsession_sections_hidden"

    private const val KEY_PREFERRED_SERVER = "fuckingsession_preferred_server"

    private val sp get() = SettingsStore.preferences

    private fun readList(key: String): List<String> =
        sp.getString(key, null).orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    var preferredServer: String
        get() = sp.getString(KEY_PREFERRED_SERVER, null)
            ?.takeIf { saved -> FuckingSessionHosts.ALL.any { it.id == saved } }
            ?: FuckingSessionHosts.AUTO
        set(value) {
            sp.edit().putString(KEY_PREFERRED_SERVER, value).apply()
        }

    var sectionOrder: List<String>
        get() {
            val all = FuckingSessionConstants.SECTIONS.map { it.key }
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

    fun visibleSections(): List<FuckingSessionConstants.Section> {
        val byKey = FuckingSessionConstants.SECTIONS.associateBy { it.key }
        val ordered = sectionOrder.mapNotNull { byKey[it] }
        val hidden = hiddenSections
        return ordered.filter { it.key !in hidden }.ifEmpty { ordered }
    }

    fun resetToDefaults() {
        sp.edit().remove(KEY_SECTION_ORDER).remove(KEY_SECTION_HIDDEN)
            .remove(KEY_PREFERRED_SERVER).apply()
    }
}
