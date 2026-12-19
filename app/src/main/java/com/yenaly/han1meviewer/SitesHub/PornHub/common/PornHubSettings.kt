package com.yenaly.han1meviewer.SitesHub.PornHub.common

import com.yenaly.han1meviewer.logic.prefs.SettingsStore

object PornHubSettings {

    private const val KEY_SECTION_ORDER = "pornhub_section_order"
    private const val KEY_SECTION_HIDDEN = "pornhub_sections_hidden"
    private const val KEY_COUNTRY = "pornhub_country"
    private const val KEY_SHOW_MOST_REPLAYED = "pornhub_show_most_replayed"
    private const val KEY_SHOW_CHAPTERS = "pornhub_show_chapters"
    private const val KEY_SHOW_SUBTITLES = "pornhub_show_subtitles"
    private const val KEY_SHOW_COMMENTS = "pornhub_show_comments"
    private const val KEY_SHOW_RELATED = "pornhub_show_related"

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

    /** "Most replayed" peak graph on the video page. */
    var showMostReplayed: Boolean
        get() = sp.getBoolean(KEY_SHOW_MOST_REPLAYED, true)
        set(value) { sp.edit().putBoolean(KEY_SHOW_MOST_REPLAYED, value).apply() }

    /** Chapter / peak-time timeline chips on the video page. */
    var showChapters: Boolean
        get() = sp.getBoolean(KEY_SHOW_CHAPTERS, true)
        set(value) { sp.edit().putBoolean(KEY_SHOW_CHAPTERS, value).apply() }

    /** Subtitles section on the video page. */
    var showSubtitles: Boolean
        get() = sp.getBoolean(KEY_SHOW_SUBTITLES, true)
        set(value) { sp.edit().putBoolean(KEY_SHOW_SUBTITLES, value).apply() }

    /** Comments tab on the video page. */
    var showComments: Boolean
        get() = sp.getBoolean(KEY_SHOW_COMMENTS, true)
        set(value) { sp.edit().putBoolean(KEY_SHOW_COMMENTS, value).apply() }

    /** Related videos at the bottom of the video page. */
    var showRelated: Boolean
        get() = sp.getBoolean(KEY_SHOW_RELATED, true)
        set(value) { sp.edit().putBoolean(KEY_SHOW_RELATED, value).apply() }

    fun resetToDefaults() {
        sp.edit().remove(KEY_SECTION_ORDER).remove(KEY_SECTION_HIDDEN).remove(KEY_COUNTRY)
            .remove(KEY_SHOW_MOST_REPLAYED).remove(KEY_SHOW_CHAPTERS).remove(KEY_SHOW_SUBTITLES)
            .remove(KEY_SHOW_COMMENTS).remove(KEY_SHOW_RELATED).apply()
    }
}
