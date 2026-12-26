package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common

import com.yenaly.han1meviewer.logic.prefs.SettingsStore

object XXXParodyHDSettings {

    private const val KEY_SECTION_ORDER = "xxxparodyhd_section_order"
    private const val KEY_SECTION_HIDDEN = "xxxparodyhd_sections_hidden"

    private val sp get() = SettingsStore.preferences

    private fun readList(key: String): List<String> =
        sp.getString(key, null).orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    var sectionOrder: List<String>
        get() {
            val all = XXXParodyHDConstants.SECTIONS.map { it.key }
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

    fun visibleSections(): List<XXXParodyHDConstants.Section> {
        val byKey = XXXParodyHDConstants.SECTIONS.associateBy { it.key }
        val ordered = sectionOrder.mapNotNull { byKey[it] }
        val hidden = hiddenSections
        return ordered.filter { it.key !in hidden }.ifEmpty { ordered }
    }

    fun savedVote(postId: String): String? =
        sp.getString("${KEY_VOTE_PREFIX}$postId", null)

    fun rememberVote(postId: String, choice: String) {
        sp.edit().putString("${KEY_VOTE_PREFIX}$postId", choice).apply()
    }

    fun resetToDefaults() {
        sp.edit().remove(KEY_SECTION_ORDER).remove(KEY_SECTION_HIDDEN).apply()
    }

    private const val KEY_VOTE_PREFIX = "xxxparodyhd_vote_"
}
