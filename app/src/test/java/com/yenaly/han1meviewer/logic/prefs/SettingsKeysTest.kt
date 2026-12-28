package com.yenaly.han1meviewer.logic.prefs

import com.yenaly.han1meviewer.SiteType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SettingsKeysTest {

    private val sites = listOf(
        "Coser", "Coomer", "Cosplaytele", "Cosplayboobs", "HornySimp", "Thotvid", "XXXTube",
        "FullVideos", "FuckingSession", "StrawberryFields", "LeakGallery", "RedGifs", "Wumaobi",
        "SupJav", "BestBondageVideos", "PornHoarder",
    )

    private fun settingsFile(site: String): File {
        val rel = "src/main/java/com/yenaly/han1meviewer/SitesHub/$site/common/${site}Settings.kt"
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.isFile }
            ?: error("cannot find $rel from ${File(".").absoluteFile}")
    }

    @Test
    fun whitelistCoversTheKeysDeclaredInSiteSettingsFiles() {
        val declared = sites.flatMap { site ->
            Regex("""const val KEY_\w+\s*=\s*"([^"]+)"""")
                .findAll(settingsFile(site).readText()).map { it.groupValues[1] }.toList()
        }.toSet()
        assertEquals(46, declared.size)
        assertEquals(
            "sensitive-named keys must be excluded from the whitelist",
            emptySet<String>(),
            declared.filterTo(mutableSetOf()) { LegacyKeyMapper.isSensitiveKey(it) },
        )
        assertEquals(
            "whitelist must cover every declared site setting key",
            emptySet<String>(),
            declared.filterNotTo(mutableSetOf()) { it in SettingsKeys.SITE_SETTING_KEYS },
        )
        assertTrue("show_played_indicator" in SettingsKeys.SITE_SETTING_KEYS)
    }

    @Test
    fun siteSettingKeysAreManagedAndNotSensitive() {
        SettingsKeys.SITE_SETTING_KEYS.forEach {
            assertFalse("$it must not be sensitive", LegacyKeyMapper.isSensitiveKey(it))
            assertTrue("$it must be managed", SettingsKeys.isManaged(it))
        }
    }

    @Test
    fun authAndCookieKeysOfTheSixteenSitesAreNeverManaged() {
        listOf(
            "wumaobi_auth_cookies", "wumaobi_user_name", "login_cookie", "cf_cookie",
            "missav_cf_clearance", "rouvideo_user_id", "xhamster_user_cache", "supjav_token",
        ).forEach { assertFalse("$it must not be managed", SettingsKeys.isManaged(it)) }
    }

    @Test
    fun networkKeysFollowTheSuffixRuleForEverySite() {
        for (site in SiteType.entries) {
            for (base in listOf("proxy_type", "proxy_ip", "proxy_port", "use_doh", "doh_preset",
                "doh_custom_url", "doh_bootstrap_ips", "doh_timeout_seconds", "use_built_in_hosts",
                "custom_hosts_data", "use_custom_mirror_site", "custom_mirror_site",
                "append_custom_mirror_path", "site_base_url")) {
                val key = SettingsKeys.siteKey(base, site)
                assertTrue("$key must be managed", SettingsKeys.isManaged(key))
                if (site == SiteType.HANIME) assertEquals(base, key) else
                    assertEquals(base + "__" + site.name.lowercase(), key)
            }
        }
        listOf("domain_name", "selectedBaseUrl", "last_hanime_domain", "missav_base_url",
            "hentaimama_base_url", "javchu_base_url").forEach { assertTrue(it, SettingsKeys.isManaged(it)) }
        assertEquals(
            "sensitive keys must not be managed",
            emptySet<String>(),
            SettingsKeys.SITE_SETTING_KEYS.filterTo(mutableSetOf()) { LegacyKeyMapper.isSensitiveKey(it) },
        )
    }

    @Test
    fun everyNonSensitiveKeyIsManagedSincePhase3() {
        listOf("use_dark_mode", "site_type", "download_wifi_only", "hentaimama_card_height_multiplier",
            "missav_preferred_quality", "onair_mirror_index", "strawberry_mirror_index",
            "allow_pip_mode", "KEY_TREE_URI", "proxy_type__notasite", "xhamster_pref_quality",
            "rouvideo_tab_order").forEach {
            assertFalse("$it must not be sensitive", LegacyKeyMapper.isSensitiveKey(it))
            assertTrue("$it must be managed", SettingsKeys.isManaged(it))
        }
    }

    @Test
    fun managedIsAStrictSupersetOfTheSubStep1Rule() {
        val probes = SettingsKeys.SITE_SETTING_KEYS + SiteType.entries.flatMap { site ->
            listOf("proxy_type", "use_doh", "site_base_url", "custom_hosts_data")
                .map { SettingsKeys.siteKey(it, site) }
        } + listOf("domain_name", "selectedBaseUrl", "use_dark_mode", "login_cookie", "x_token")
        for (key in probes) {
            if (SettingsKeys.isManagedInSubStep1(key)) assertTrue(key, SettingsKeys.isManaged(key))
        }
        assertFalse(SettingsKeys.isManaged("login_cookie"))
        assertFalse(SettingsKeys.isManagedInSubStep1("login_cookie"))
    }

    @Test
    fun cookieAuthAndTokenKeysOfEveryMigratedSiteAreNeverManaged() {
        listOf(
            "rouvideo_user_id", "rouvideo_cookies_raw", "xhamster_cookies_v1", "xhamster_user_cache",
            "hentaimama_user_name", "hm_cf_clearance", "missav_cf_clearance", "missav_uuid",
            "onair_cookies_raw", "strawberry_cookies_raw", "strawberry_auth_token", "cookie", "cf_cookie",
        ).forEach { assertFalse("$it must not be managed", SettingsKeys.isManaged(it)) }
    }
}
