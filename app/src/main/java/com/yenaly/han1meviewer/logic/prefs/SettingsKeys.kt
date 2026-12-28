package com.yenaly.han1meviewer.logic.prefs

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys

object SettingsKeys {

    const val SEP = "__"
    const val LAST_HANIME_DOMAIN = "last_hanime_domain"
    const val MISSAV_BASE_URL = "missav_base_url"
    const val HENTAIMAMA_BASE_URL = "hentaimama_base_url"
    const val JAVCHU_BASE_URL = "javchu_base_url"
    const val SITE_BASE_URL = "site_base_url"

    private val SUFFIXED_BASES: Set<String> = setOf(
        SettingsPreferenceKeys.USE_CUSTOM_MIRROR_SITE,
        SettingsPreferenceKeys.CUSTOM_MIRROR_SITE,
        SettingsPreferenceKeys.APPEND_CUSTOM_MIRROR_PATH,
        SettingsPreferenceKeys.PROXY_TYPE,
        SettingsPreferenceKeys.PROXY_IP,
        SettingsPreferenceKeys.PROXY_PORT,
        SettingsPreferenceKeys.USE_DOH,
        SettingsPreferenceKeys.DOH_PRESET,
        SettingsPreferenceKeys.DOH_CUSTOM_URL,
        SettingsPreferenceKeys.DOH_BOOTSTRAP_IPS,
        SettingsPreferenceKeys.DOH_TIMEOUT_SECONDS,
        SettingsPreferenceKeys.USE_BUILT_IN_HOSTS,
        SettingsPreferenceKeys.CUSTOM_HOSTS_DATA,
        SITE_BASE_URL,
    )

    private val BARE_KEYS: Set<String> = setOf(
        SettingsPreferenceKeys.DOMAIN_NAME,
        SettingsPreferenceKeys.SELECTED_BASE_URL,
        LAST_HANIME_DOMAIN,
        MISSAV_BASE_URL,
        HENTAIMAMA_BASE_URL,
        JAVCHU_BASE_URL,
    )

    val SITE_SETTING_KEYS: Set<String> = setOf(
        "coomer_photo_columns", "coomer_viewer_tap_next",
        "coser_photo_columns", "coser_pref_quality", "coser_viewer_tap_next",
        "cosplayboobs_photo_columns", "cosplayboobs_pref_quality", "cosplayboobs_viewer_tap_next",
        "cosplaytele_photo_columns", "cosplaytele_pref_quality", "cosplaytele_viewer_tap_next",
        "fuckingsession_section_order", "fuckingsession_sections_hidden", "fuckingsession_preferred_server",
        "bestbondagevideos_section_order", "bestbondagevideos_sections_hidden",
        "fullvideos_pref_quality", "fullvideos_section_order", "fullvideos_sections_hidden",
        "hornysimp_section_order", "hornysimp_sections_hidden",
        "leakgallery_default_section", "leakgallery_photo_columns", "leakgallery_viewer_tap_next",
        "redgifs_quality", "redgifs_verified_only",
        "strawberryfields_photo_columns", "strawberryfields_viewer_tap_next",
        "supjav_auto_fallback", "supjav_language", "supjav_pref_quality", "supjav_server_order",
        "supjav_servers_disabled", "supjav_subtitle_source", "supjav_subtitlecat_language",
        "supjav_subtitlecat_translate",
        "javmost_auto_fallback", "javmost_pref_quality", "javmost_subtitle_source",
        "javmost_subtitlecat_language", "javmost_subtitlecat_translate",
        "javguru_auto_fallback", "javguru_pref_quality", "javguru_subtitle_source",
        "javguru_subtitlecat_language", "javguru_subtitlecat_translate",
        "perverzija_pref_quality", "perverzija_section_order", "perverzija_sections_hidden",
        "thotvid_section_order", "thotvid_sections_hidden",
        "wumaobi_pref_quality", "wumaobi_section_order", "wumaobi_sections_hidden",
        "xxxtube_section_order", "xxxtube_sections_hidden",
        "pimpbunny_section_order", "pimpbunny_sections_hidden",
        "sxyprn_section_order", "sxyprn_sections_hidden",
        "latestleaks_section_order", "latestleaks_sections_hidden",
        "xxxparodyhd_section_order", "xxxparodyhd_sections_hidden",
        "pornhoarder_section_order", "pornhoarder_sections_hidden",
        "pornone_section_order", "pornone_sections_hidden",
        "cosplayporntube_section_order", "cosplayporntube_sections_hidden",
        "candidshiny_section_order", "candidshiny_sections_hidden",
        "camcaps_section_order", "camcaps_sections_hidden",
        "aznude_section_order", "aznude_sections_hidden",
        "pornhub_section_order", "pornhub_sections_hidden", "pornhub_country",
        "pornhub_show_most_replayed", "pornhub_show_chapters", "pornhub_show_subtitles",
        "pornhub_show_comments", "pornhub_show_related",
        SettingsPreferenceKeys.SHOW_PLAYED_INDICATOR,
    )

    private val SITE_SUFFIXES: Set<String> =
        SiteType.entries.mapTo(HashSet()) { it.name.lowercase() }

    fun siteKey(base: String, site: SiteType): String =
        if (site == SiteType.HANIME) base else base + SEP + site.name.lowercase()

    fun isManaged(key: String): Boolean = !LegacyKeyMapper.isSensitiveKey(key)

    fun isManagedInSubStep1(key: String): Boolean {
        if (LegacyKeyMapper.isSensitiveKey(key)) return false
        if (key in BARE_KEYS || key in SITE_SETTING_KEYS || key in SUFFIXED_BASES) return true
        val at = key.indexOf(SEP)
        if (at <= 0) return false
        return key.substring(0, at) in SUFFIXED_BASES && key.substring(at + SEP.length) in SITE_SUFFIXES
    }
}
