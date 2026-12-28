# HentaiMama — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.HentaiMama`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/HentaiMama/common/HentaiMamaDescriptor.kt`  
**Account surface:** web login + account screen (HentaiMamaAuth)

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `HentaiMama` · `SiteType.HENTAIMAMA` |
| Category / kind | `ANIME_HENTAI` · Anime / hentai |
| Default URLs | `"https://hentaimama.io", "https://hentaimama.com", "https://hentaimama.net",` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"HentaiMama"` / `"hentaimama"` (immutable) |
| Layout/player settings | gridColumnsSetting=false, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 75 |
| Strings | `strings_sites_common.xml` — base 269, en 269, ja 105, zh-rCN 105 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (5) | `HentaiMamaConstants.kt`, `HentaiMamaDescriptor.kt`, `HentaiMamaImageLoader.kt`, `HentaiMamaOptions.kt`, `HentaiMamaUrlUtils.kt` |
| `data/local` (8) | `HentaiMamaDatabase.kt`, `HentaiMamaHistoryDao.kt`, `HentaiMamaHistoryEntity.kt`, `HentaiMamaHistoryRepo.kt`, `HentaiMamaSearchHistoryRepo.kt`, `HentaiMamaSeriesDao.kt`, `HentaiMamaSeriesEntity.kt`, `HentaiMamaSeriesRepo.kt` |
| `data/model` (7) | `HentaiMamaAccountModels.kt`, `HentaiMamaGenreModels.kt`, `HentaiMamaModels.kt`, `HentaiMamaPlaylistModels.kt`, `HentaiMamaRecentEpisodesModels.kt`, `HentaiMamaSeriesCard.kt`, `HentaiMamaUpcomingModels.kt` |
| `data/parser` (8) | `HentaiMamaAccountParser.kt`, `HentaiMamaGenreParser.kt`, `HentaiMamaParser.kt`, `HentaiMamaPlaylistParser.kt`, `HentaiMamaRecentEpisodesParser.kt`, `HentaiMamaSeriesCardParser.kt`, `HentaiMamaUpcomingParser.kt`, `HentaiMamaUtils.kt` |
| `data/remote` (7) | `HentaiMamaAccountRepo.kt`, `HentaiMamaAuth.kt`, `HentaiMamaCookieJar.kt`, `HentaiMamaNetwork.kt`, `HentaiMamaNetworkRepo.kt`, `HentaiMamaPlaylistRepo.kt`, `HentaiMamaService.kt` |
| `di` (1) | `HentaiMamaModule.kt` |
| `settings` (3) | `HentaiMamaCardSettings.kt`, `HentaiMamaVideoSettings.kt`, `HentaiMamaVideoSettingsScreen.kt` |
| `ui/account` (4) | `HentaiMamaAccountScreen.kt`, `HentaiMamaLibraryScreen.kt`, `HentaiMamaLibraryViewModel.kt`, `HentaiMamaSignInPrompt.kt` |
| `ui/components` (5) | `HentaiMamaAdvancedSearchSheet.kt`, `HentaiMamaFilterSheet.kt`, `HentaiMamaGenreSortBar.kt`, `HentaiMamaSeriesCardView.kt`, `HentaiMamaVideoCard.kt` |
| `ui/history` (2) | `HentaiMamaHistoryScreen.kt`, `HentaiMamaHistoryViewModel.kt` |
| `ui/home` (5) | `HentaiMamaHomeCategory.kt`, `HentaiMamaHomeScreen.kt`, `HentaiMamaHomeSettingsScreen.kt`, `HentaiMamaSettingsHubScreen.kt`, `HentaiMamaViewModel.kt` |
| `ui/login` (1) | `HentaiMamaWebLogin.kt` |
| `ui/navigation` (2) | `HentaiMamaHubConfig.kt`, `HentaiMamaNavHost.kt` |
| `ui/playlist` (3) | `HentaiMamaPlaylistDetailScreen.kt`, `HentaiMamaPlaylistViewModel.kt`, `HentaiMamaPlaylistsScreen.kt` |
| `ui/recent` (2) | `HentaiMamaRecentEpisodesScreen.kt`, `HentaiMamaRecentEpisodesVoewModel.kt` |
| `ui/search` (1) | `HentaiMamaSearchScreen.kt` |
| `ui/series` (1) | `HentaiMamaSeriesScreen.kt` |
| `ui/upcoming` (2) | `HentaiMamaUpcomingScreen.kt`, `HentaiMamaUpcomingViewModel.kt` |
| `ui/video` (8) | `HentaiMamaEpisodeGallery.kt`, `HentaiMamaEpisodeHandler.kt`, `HentaiMamaEpisodeHeader.kt`, `HentaiMamaEpisodeNav.kt`, `HentaiMamaMirrorSelector.kt`, `HentaiMamaVideoPlayer.kt`, `HentaiMamaVideoScreen.kt`, `HentaiMamaVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `HentaiMamaAccountRoute`, `HentaiMamaHistoryRoute`, `HentaiMamaHomeRoute`, `HentaiMamaHomeSettingsRoute`, `HentaiMamaLibraryRoute`, `HentaiMamaPlaylistDetailRoute`, `HentaiMamaPlaylistsRoute`, `HentaiMamaRecentEpisodesRoute`, `HentaiMamaSearchRoute`, `HentaiMamaSeriesRoute`, `HentaiMamaSettingsHubRoute`, `HentaiMamaUpcomingRoute`, `HentaiMamaVideoRoute`, `HentaiMamaVideoSettingsRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoCode`, `path`, `resumePosition`

Descriptor hooks: deep link=no, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: yes
- `SiteVideoGridLayout`: no
- `SiteVideoMetaRow`: yes
- `SiteVideoInfoBox`: yes
- `SiteVideoTags`: yes
- `SiteVideoActionBar`: yes
- `SiteHistoryScreen`: no
- `SiteHubConfig`: yes
- `LoginLockedScreen`: no
- `LoginLockedContent`: no
- `CloudflareManager`: no
- `SitePagedListViewModel`: no
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

URL literals in constants: `https://hentaimama.io`

Parser files: `data/parser/HentaiMamaAccountParser.kt`, `data/parser/HentaiMamaGenreParser.kt`, `data/parser/HentaiMamaParser.kt`, `data/parser/HentaiMamaPlaylistParser.kt`, `data/parser/HentaiMamaRecentEpisodesParser.kt`, `data/parser/HentaiMamaSeriesCardParser.kt`, `data/parser/HentaiMamaUpcomingParser.kt`, `data/parser/HentaiMamaUtils.kt`

Parser functions (first 18): `parseAccount`, `playlistOf`, `parseEpisodes`, `add`, `parse`, `parseSeriesCards`, `parseUnifiedCards`, `parseHeader`, `parseSortBar`, `parsePaginator`, `buildGenreUrl`, `parseVideoList`, `parseSearchResults`, `parseCardList`, `parseSeriesDetail`, `parseEpisodeDetail`, `parseSeriesHero`, `statByLabel`

Remote/repository files: `data/remote/HentaiMamaAccountRepo.kt`, `data/remote/HentaiMamaAuth.kt`, `data/remote/HentaiMamaCookieJar.kt`, `data/remote/HentaiMamaNetwork.kt`, `data/remote/HentaiMamaNetworkRepo.kt`, `data/remote/HentaiMamaPlaylistRepo.kt`, `data/remote/HentaiMamaService.kt`

Auth/account files: `data/model/HentaiMamaAccountModels.kt`, `data/parser/HentaiMamaAccountParser.kt`, `data/remote/HentaiMamaAccountRepo.kt`, `data/remote/HentaiMamaAuth.kt`, `ui/account/HentaiMamaAccountScreen.kt`, `ui/login/HentaiMamaWebLogin.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- 164 base string key(s) missing from `values-ja` for `strings_sites_common.xml` (Android falls back to default `values`).
- 164 base string key(s) missing from `values-zh-rCN` for `strings_sites_common.xml` (Android falls back to default `values`).
- No `deepLink` lambda in descriptor; confirm whether deep links are handled elsewhere or unsupported.
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/HentaiMama` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
