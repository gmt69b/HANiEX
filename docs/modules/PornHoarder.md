# PornHoarder — module analysis

**Audit level:** Deep (source + live-site verification, 2026-12-27/28)
**Package:** `com.yenaly.han1meviewer.SitesHub.PornHoarder`
**SiteType:** `PORNHOARDER` · **Category:** `VIDEO_PLATFORM` · **Descriptor:** `common/PornHoarderDescriptor.kt`
**Live base URL:** `https://ww8.pornhoarder.org` (configurable in Network Settings; default host list `pornhoarder.org`)

---

## 1. Snapshot

| Item | Value |
|---|---|
| Content kind | Video tube with indexed categories, pornstars, studios, channels/users |
| Default URL | `https://ww8.pornhoarder.org` |
| Mirror / host allow-list | `pornhoarder.org`, `*.pornhoarder.org`, `pornhoarder.tv`, `*.pornhoarder.tv` for deep-link parsing; network prefs known hosts default `pornhoarder.org` |
| Cloudflare fronted (descriptor flag) | `false` — live pages can still intermittently return a Cloudflare challenge; session probing treats 403/5xx as transient |
| Account | Native `/login/` form with hCaptcha WebView widget; WebView fallback for signup/reset/website login |
| Bottom tab | **My Subscriptions** (`supportsSubscriptions = true`, `usesPagesTab = false`), matching XHamster's tab model |
| Grid/card settings | `gridColumnsSetting = true`; card ratio 5:3 (`PORNHOARDER_VIDEO_CARD_RATIO`) |
| Download folder / check-in key | `PornHoarder` / `pornhoarder` (immutable on-disk contracts) |
| History database | Room `pornhoarder_history.db`, table `pornhoarder_watch_history` |
| Localization | 154 keys per locale in `values`, `values-en`, `values-ja`, `values-zh-rCN` (`strings_site_pornhoarder.xml`) |
| Tests | `PornHoarderParsingTest` (helpers, pagination, cards, detail, terms, subscriptions, settings, extractors) |

---

## 2. Module map

```
SitesHub/PornHoarder/
├── common/
│   ├── PornHoarderAuth.kt          session cookie store, login-state StateFlow, bounded /watchlist/ probe, logout
│   ├── PornHoarderConstants.kt     base URL, sections, paging rules, server IDs, deep-link helpers
│   ├── PornHoarderDescriptor.kt    SiteDescriptor + drawer sections + deep link + download/settings behaviors
│   ├── PornHoarderImageLoader.kt   image loader with host/cookie handling
│   ├── PornHoarderLoginMode.kt     SIGNUP / RESET / LOGIN WebView modes
│   └── PornHoarderSettings.kt      playback/network preference keys and resetDefaults
├── data/
│   ├── local/                      Room DB: PornHoarderDatabase, HistoryDao, HistoryEntity
│   ├── model/PornHoarderModels.kt  search filters, card/channel/detail/account models
│   ├── parser/PornHoarderParser.kt Jsoup card/list/detail/terms/settings/empty-page parsing
│   ├── remote/
│   │   ├── PornHoarderService.kt   Retrofit GET service
│   │   ├── PornHoarderNetwork.kt   SiteNetwork + cookie replay/persistence + stream referer map
│   │   ├── PornHoarderRepo.kt      listing/search/detail/account actions/login/settings/logout
│   │   ├── PornHoarderExtractors.kt pure stream-host extractors (gateway, streamtape, voe, mixdrop, lulu, dood, generic)
│   │   └── PornHoarderStreamResolver.kt gateway -> embed host -> playable sources (max 6)
│   └── repository/                 PornHoarderHistoryRepo, PornHoarderHistoryStore
├── di/PornHoarderModule.kt         Room + descriptor multibinding
└── ui/
    ├── account/                    Account screen + hCaptcha widget + account settings screen/VM
    ├── browse/                     Terms directories (categories/pornstars/studios) + VM
    ├── history/                    History screen + VM
    ├── home/                       Home, list, list VM, shared card/grid, watched-state helper
    ├── login/PornHoarderWebLogin.kt WebView fallback login/signup/reset
    ├── navigation/                 NavHost routes + HubConfig (tab sections + gating)
    ├── search/                     Search screen with filters
    ├── settings/                   Playback/network settings screen
    └── video/                      Detail screen, video player, video VM
```

Hilt wiring: `PornHoarderNetwork`, `PornHoarderRepo`, `PornHoarderStreamResolver`, `PornHoarderImageLoader`, history repo/store and ViewModels are injected; legacy call sites use companion bridges (`PornHoarderRepo.instance()`, `PornHoarderNetwork.get()`) backed by `Site*EntryPoint` accessors.

---

## 3. Routes & navigation

Defined in `ui/navigation/PornHoarderNavHost.kt` (`@Serializable` Nav3 keys):

| Route | Arguments | Purpose |
|---|---|---|
| `PornHoarderHomeRoute` | — | Home tabs/sections |
| `PornHoarderSettingsHubRoute` | — | Redirects to global settings hub |
| `PornHoarderSettingsRoute` | — | Site playback/troubleshooting settings |
| `PornHoarderSearchRoute(query)` | optional initial query | AJAX search with sort/date/author/server filters |
| `PornHoarderVideoRoute(videoCode, resumePosition)` | `slug/token`, resume ms | Video detail/player |
| `PornHoarderListRoute(title, path)` | path (`/watchlist/`, `/subscriptions/`, channel, etc.) | Paged list screen |
| `PornHoarderTermsRoute(title, path)` | `/categories/`, `/pornstars/`, `/studios/` | Term directory grid |
| `PornHoarderHistoryRoute` | — | Local watch history |
| `PornHoarderAccountRoute` | — | Sign in / signed-in account hub |
| `PornHoarderAccountSettingsRoute` | — | Account preferences, e-mail, password, My Feed, channel images |

Hub (`PornHoarderHubConfig`):
- Bottom tab **My Subscriptions** (`SiteSubscriptionRoute`, card grid):
  1. **My Subscriptions** feed card -> `PornHoarderListRoute(..., "/subscriptions/")`, gated with `SiteHubEntry.gated`.
  2. Browse pages (`trending-videos`, popular search, random).
  3. Index pages (`categories`, `pornstars`, `studios`), terms paths becoming `PornHoarderTermsRoute`.
- Library/account routes are wired through the descriptor drawer (Home, Check-in, Search, popular/terms entries, Watch History, gated Watchlist/Favourites/Subscriptions/Account Settings, Account).

**Gating contract:** `PornHoarderListScreen` and `PornHoarderAccountSettingsScreen` render the shared `LoginLockedScreen` (`ui/component/content/LoginLockedContent.kt`) when signed out for `/watchlist`, `/favourite-videos`, `/subscriptions` and account settings. Drawer gated entries always open their destination (not the account form) so the same lock page is shown. The lock page's Sign in action opens `PornHoarderAccountRoute`.

---

## 4. URL scheme & pagination

`PornHoarderConstants` normalizes list paths and builds paged URLs (`pagedUrl(path, page)`):

| Path type | Page 1 | Page N | Notes |
|---|---|---|---|
| `/hp/` | `/hp/` | `/hp/` | Latest home |
| `/trending-videos/` | `/trending-videos/` | `/trending-videos/?page=N` | Query pagination |
| `/search/...` | original query | original query | AJAX endpoint handles paging |
| `/pornstars/` | `/pornstars/` | `/pornstars/?page=N` | Terms page (paged) |
| `/categories/`, `/studios/`, `/random-videos/` | `/.../` | `/.../` | Static/single listing |
| `/tag|pornstar|studio/<name>/` | normalized to `/.../<name>/videos/` | `/.../<name>/videos/page/N/` | Channel pages open "All Videos" |
| `/user/<name>/` | `/user/<name>/` | `/user/<name>&action=videos&page=N` | User channel paging |
| `/watchlist/`, `/favourite-videos/`, `/subscriptions/` | `/path/` | `/path/?page=N` | **Live verified**: account lists use query paging, not `/page/N/` |

Video code: `slug/token` extracted from `/video/<slug>/<token>`; tokens/segments are URL-decoded. `isTermsPath` matches `/categories/`, `/pornstars/`, `/studios/`; `isChannelPath` matches tag/pornstar/studio/user base and videos paths.

Search request (`POST {BASE_URL}/ajax_search.php`, XHR):
- fields: `search`, `sort`, `date`, `author`, `servers[]` (one per checked server), `page`.
- sort: `0` Date, `1` Relevance, `2` Popularity.
- date: `0` Any, `1` 3 days, `2` Week, `3` Month, `4` 6 months.
- author: `0` Any, `1` PornHoarder, `2` Users.
- server IDs: doodstream 21, mixdrop 12, streamtape 25, voe 29, netu 35, filemoon 40, streamwish 41, vidguard 42, vidhide 43, vee 44, lulustream 45, bigwarp 47, vidnest 48. Unknown ID 33 omitted.

---

## 5. Parsing contracts (`PornHoarderParser`)

### List/cards (`parseListPage`)
- Primary card selector: `.video-list .video:not(.category)`; fallbacks `.video-list article:not(.category)`, then `article.video:not(.category)`.
- Category/term cards (`.video.category`, e.g. pornstar) are excluded from video lists.
- Card link: `a.video-link[href]` -> code via `/video/<slug>/<token>`; cover from `.video-image` real image attrs (`data-src`/`src`/`srcset`, normalized to absolute PornHoarder image hosts); title from `h1`/`.video-content h1`; duration `.video-length`; metadata `.video-meta .item` (host icon name, relative date, file size). `currentArtist` holds host label, `uploadTime` holds relative date.
- Card actions parsed from `.js_options_watchlist_add/remove` and `.js_options_favourites_add/remove` (`data-id`, `data-action`), exposed per code in `PornHoarderListPage.cardActions`.
- Channel button parsed from `.channel-option` / `.js_channel_favourites_*` (`data-id`, `data-channel-type`, `data-action`).
- Next page: `li.next` / `#search-pagination` `data-page`/page href handling; `parseListPage(page)` avoids false "next" on last pages.
- `isAccountEmptyPage(html)` distinguishes an explicitly empty account list ("There are no videos", "no videos found", "You have no", "No subscriptions") from an unreadable/challenged page.

### Detail (`parseDetail`)
- Structured `application/ld+json` `VideoObject`: title, thumbnail, upload date, embed URL; HTML `h1` overrides/normalizes title.
- Metadata from `.video-info .item` text/`title` attributes: age ("found ..."), host ("hosted on ..."), size ("video size is ..."), duration ("video duration is ..."); ISO/clock duration parsing.
- `.video-player iframe[src]` / embed URL extracts player token; gateway links `pornhoarder.net/player.php?video=...`, downloads `download.php?video=...`.
- Description `.video-detail-description`; server alternatives `parseServers` (`.video-detail-servers a`, code from `/video/...`); pornstars/tags/studios via `detailLinks` prefix selectors; related videos parsed through the card parser with actions (`parseRelatedActions`).
- Detail favourite/like state from `.js_detail_options_favourites_*`, `.js_detail_options_thumbs_up` (`data-id`, `data-action`).

### Terms (`parseTermsPage`)
- `.video-list .video.category` cards -> title, href/path, optional count (`.video-content-meta`), cover (categories/pornstars/studios images).
- Title from `.page-header h1` or fallback; next page from pagination (`li.next`/data-page).

### Account settings / form messages
- `parseAccountSettings`: reads checked/selected values for orientation (`sexual-orientation`), theme, image size, interface size, plus `email` and My Feed `keywords`.
- `parseFormMessage`: maps `.alert-success` -> ok, `.alert-error`/`.alert-danger` -> failure, message text; repo detects "logged in" errors to clear stale session.

---

## 6. Stream resolution & downloads

Chain (`PornHoarderStreamResolver`):
1. Detail page gives token (player iframe/embed URL or `/video` token fallback).
2. POST `https://pornhoarder.net/player.php?video=<token>` with `FormBody("play" = "")`, Referer = site/detail page, Origin = site base; response contains an embedded iframe (ads filtered) -> embed URL.
3. Resolve embed by host/extractors:
   - streamtape (`robotlink`/`ideoooolink` deobfuscation, substring chain)
   - voe (redirect + rot13/marker/base64/char-shift payload -> source/fallback m3u8)
   - mixdrop (`MDCore.wurl`, including packed JS unpack)
   - lulustream (`file: ...m3u8`, including packed JS unpack)
   - doodstream (`/pass_md5/` -> prefix + random token/expiry)
   - generic media URL scan ignoring ad/tracker hosts; nested iframe one-hop fallback.
4. Sources are deduplicated, sorted by height desc, max 6. Highest-height source selected for playback/download; resolver referer remembered per video code in `PornHoarderNetwork` for downloads/player.
5. If primary token fails, repo tries up to 3 alternative server video pages from detail `servers`.

Gateway hosts `pornhoarder.net` serve player/download; ignore list includes magsrv, pemsrv, exoclick, juicyads, trafficjunky, doubleclick, googlesyndication, wpadmngr, cloudflareinsights, google-analytics, googletagmanager.

---

## 7. Account, session & settings flow

### State
- `PornHoarderAuth` stores cookie header + logged-in flag + username in private `SharedPreferences` (not included in settings backups).
- `loggedIn`/`username` are `StateFlow`s; `reload()` re-reads prefs.
- Cookie header replayed into OkHttp cookie jar before requests; `PornHoarderNetwork` saves rotated cookies after responses (`persistFromJar`) and remembers stream referers.

### Sign-in
- Native form on `PornHoarderAccountScreen`: username, password, hCaptcha widget (`PornHoarderCaptcha`, WebView JS bridge, sitekey `a59db3a6-730e-4ae4-a6da-f70644ae297a`).
- `PornHoarderRepo.login` POSTs form-urlencoded to `/login/` with `username`, `password`, `h-captcha-response`, `login=1`; validates alert errors/has-login-form, calls `PornHoarderAuth.onLoginFinished()` (merges session cookies), then `checkSession()`.
- WebView fallback (`PornHoarderWebLogin`) for signup/reset/website login; copies WebView cookies on finish.
- `checkSession()` probes `GET /watchlist/` with `noRedirectClient` (no redirect following, `FORCE_NETWORK`, 8s call timeout, 10s coroutine timeout):
  - 301..308 to `/login` -> `false`; other redirect -> `true`
  - 403 / 5xx -> `null` (transient, keep saved session)
  - 200 with login markers (`name=username`, `h-captcha`) -> `false`; else `true`, extracts username from `/user/<name>/` link or title.
- Account screen no longer blocks on a "Checking…" card: saved sessions verify in background; form stays usable until a definitive result; expired session shows message and sign-in form. Stuck-checking report fixed by removing unbounded startup check and bounding probe.
- Logout: `GET /login/?action=logout` first, then `PornHoarderAuth.logout()` clears prefs/jar/WebView cookies.

### Account lists & gating
- `accountList` checks session if needed, fetches `/watchlist/`, `/favourite-videos/`, `/subscriptions/` paged with `?page=N`; detects stale login page -> `logout()` and throws sign-in error; empty page with no recognized empty copy throws "Could not read your ...".
- `PornHoarderListScreen` shows `LoginLockedScreen` for those paths while signed out.
- Live `/subscriptions/` test (signed in) returned 50 normal `.video-list .video` cards on page 1 and 6 on `?page=2`, confirming normal card parsing and query pagination. Test subscription removed afterwards.
- Live `/watchlist/` signed-in HTML has no `username`/password/hCaptcha markers, confirming login-page detection is safe.

### Account actions
- `POST /ajax.php?type=favourites|watchlist&action=add|remove` with `video_id=<token>`; `type=thumbs_up` with `video_id`; `type=channel&action=add|remove&channel_type=<type>` with `channel_id`. XHR headers + Referer; response `code::message` parsed (`1::` = success).
- Card overflow actions sheet toggles watchlist/favourite with optimistic state from returned action; detail screen has favourite/like/watchlist actions.
- Account settings (`/settings/` and `/channel-settings/`): preferences, e-mail, password, My Feed keywords via form POST; avatar/background via multipart fields `avatar`/`background`; `.alert-*` response banners; login errors clear stale session.

---

## 8. UI contract alignment

- Cards/grid: uses shared `SiteVideoCard` and `SiteVideoGridLayout` with responsive columns respecting `gridColumnsSetting`; 5:3 landscape ratio; metadata shown: duration, relative upload time, host/uploader subtitle, watched state; card overflow menu offers watchlist/favourite. Related videos use the same 5:3 card grid (`FlowRow` with computed columns and filler cells) and match website layout.
- Terms/index pages: `PornHoarderTermsScreen` renders categories/pornstars/studios as image term cards (cover, title, count) with paging and search/filter interactions matching live directory cards.
- Detail page: shared `SiteVideoTitle`, `SiteVideoMetaRow`, `SiteVideoActionBar`, `SiteVideoInfoBox`, `SiteVideoTags`; related videos last; player controls/quality/embed/downloads/subtitles stay below actions.
- Search: one screen with filter bar (sort/date/author/server chips + reset), paged AJAX results.
- History: shared `SiteHistoryScreen`; local Room history; all-history fallback route wired via `SiteHubDefaults` (`PORNHOARDER -> PornHoarderHistoryRoute`).
- Bottom tab: `usesPagesTab = false` -> `my_subscribe` title + `Subscriptions` icon; subscription hub includes gated feed card plus browse/index cards so pages stay reachable.
- Localization: new `pornhoarder_subscriptions_feed_hint` added to all four locales; all module strings live in matching `strings_site_pornhoarder.xml` files.

---

## 9. Audit findings & changes

| Finding | Evidence | Resolution |
|---|---|---|
| Bottom bar showed "Pages"/Dashboard while XHamster-style subscription tab was expected | `usesPagesTab = true` in descriptor; user report | Flipped to `usesPagesTab = false`; hub now has gated **My Subscriptions** feed card plus browse/index cards |
| No lock/gate page on account-only destinations | Drawer redirected anonymous users to account; list/settings had no gate | Drawer gated entries open destinations; `PornHoarderListScreen` + `PornHoarderAccountSettingsScreen` render shared `LoginLockedScreen` |
| Login stuck on "Checking account…" | Account screen initialized/persisted blocking `checking` state around session probe | Removed blocking checking card/state; bounded background probe (8s call, 10s coroutine, 12s UI guard); form remains usable; stale session still detected |
| Account list pagination used `/page/N/` | Live `/subscriptions/?page=2` + `/watchlist/` verified query paging | Added `ACCOUNT_PAGED_PATHS` `?page=N` handling + unit tests |
| Account lists could look "empty" on challenge/unreadable HTML | Parsed zero cards silently | Added `isAccountEmptyPage` and repo error when unknown page parses empty; stale login page logs out |
| Session probe could hang or use cache | No timeout on `checkSession` | Added `FORCE_NETWORK`, call timeout, coroutine timeout, transient-null semantics |
| Subscription feed missing from hub | Bottom tab only showed pages | Added `subscriptions_feed` card with locked state and route to `/subscriptions/` |

Prior PornHoarder commits in this branch also fixed: website-like 5:3 cards/grids, term grids, favourite/like/watchlist/channel actions, custom hCaptcha login, account settings, AJAX search filters, LeakGallery session clearing on cookie clear, and token URL decoding.

---

## 10. Remaining risks / follow-ups

1. **Device verification pending:** custom hCaptcha WebView bridge, AJAX toggle responses under live Cloudflare challenge, multipart avatar/background upload, native login on physical device. CI only compiles debug APK; no runtime tests.
2. **Cloudflare challenges:** live pages intermittently show challenge. `checkSession` returns `null` (keeps session), but list/settings may show error until retry; could surface a dedicated "challenge/retry" hint later.
3. **Login fallback:** native login depends on `h-captcha-response` token accepted by `/login/`; website WebView login remains fallback. Manual signup/reset still use WebView.
4. **Stream resolver:** gateway/embed markup can change; lulustream/dood/voe extraction covered by unit fixtures only for streamtape currently (`PornHoarderParsingTest` has gateway/streamtape; add fixtures for voe/mixdrop/lulu/dood when captured).
5. **Tests:** unit tests are not executed by CI workflow; run `./gradlew testDebugUnitTest --tests '*PornHoarder*'` locally/CI when a Java+Android SDK environment is available.
6. **String hygiene:** `pornhoarder_account_checking` is now unused but kept in all locales; safe to remove in a cleanup pass.

---

## 11. Change log for this analysis

- 2026-12-28: Deep module doc added; bottom tab switched to My Subscriptions; gated subscription/settings/list routes; bounded session probe and removed blocking check; account list `?page=N` + empty-page handling + tests; four-locale hub hint string.
