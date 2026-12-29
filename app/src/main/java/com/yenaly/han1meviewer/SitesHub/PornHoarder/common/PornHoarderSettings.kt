package com.yenaly.han1meviewer.SitesHub.PornHoarder.common

import com.yenaly.han1meviewer.logic.prefs.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PornHoarderSettings {

    private const val KEY_SECTION_ORDER = "pornhoarder_section_order"
    private const val KEY_SECTION_HIDDEN = "pornhoarder_sections_hidden"
    private const val KEY_ORIENTATION = "pornhoarder_orientation"

    const val DEFAULT_ORIENTATION = 2

    private val sp get() = SettingsStore.preferences

    private val _orientationEpoch = MutableStateFlow(0)
    val orientationEpoch: StateFlow<Int> = _orientationEpoch.asStateFlow()

    private fun readList(key: String): List<String> =
        sp.getString(key, null).orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    var sectionOrder: List<String>
        get() {
            val all = PornHoarderConstants.SECTIONS.map { it.key }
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

    /** Site preference: 2 = bi, 1 = gay, 0 = straight. */
    var orientation: Int
        get() = sp.getInt(KEY_ORIENTATION, DEFAULT_ORIENTATION).takeIf { it in 0..2 }
            ?: DEFAULT_ORIENTATION
        set(value) {
            val clean = if (value in 0..2) value else DEFAULT_ORIENTATION
            val previous = orientation
            sp.edit().putInt(KEY_ORIENTATION, clean).apply()
            if (previous != clean) bumpOrientationEpoch()
        }

    private fun bumpOrientationEpoch() {
        _orientationEpoch.value = _orientationEpoch.value + 1
    }

    fun visibleSections(): List<PornHoarderConstants.Section> {
        val byKey = PornHoarderConstants.SECTIONS.associateBy { it.key }
        val ordered = sectionOrder.mapNotNull { byKey[it] }
        val hidden = hiddenSections
        return ordered.filter { it.key !in hidden }.ifEmpty { ordered }
    }

    fun resetToDefaults() {
        sp.edit().remove(KEY_SECTION_ORDER).remove(KEY_SECTION_HIDDEN).apply()
    }
}
