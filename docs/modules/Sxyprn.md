# Sxyprn — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Sxyprn`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Sxyprn/common/SxyprnDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Sxyprn` · `SiteType.SXYPRN` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://sxyprn.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"Sxyprn"` / `"sxyprn"` (immutable) |
| Layout/player settings | — |
| Kotlin files | 29 |
| Strings | `strings_site_sxyprn.xml` — base 29, en 29, ja 29, zh-rCN 29 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `SxyprnConstants.kt`, `SxyprnDescriptor.kt`, `SxyprnImageLoader.kt`, `SxyprnSettings.kt` |
| `data/local` (3) | `SxyprnDatabase.kt`, `SxyprnHistoryDao.kt`, `SxyprnHistoryEntity.kt` |
| `data/model` (1) | `SxyprnModels.kt` |
| `data/parser` (1) | `SxyprnParser.kt` |
| `data/remote` (3) | `SxyprnNetwork.kt`, `SxyprnRepo.kt`, `SxyprnService.kt` |
| `data/repository` (2) | `SxyprnHistoryRepo.kt`, `SxyprnHistoryStore.kt` |
| `di` (1) | `SxyprnModule.kt` |
| `ui/history` (2) | `SxyprnHistoryScreen.kt`, `SxyprnHistoryViewModel.kt` |
| `ui/home` (5) | `SxyprnHomeScreen.kt`, `SxyprnListScreen.kt`, `SxyprnListViewModel.kt`, `SxyprnVideoGrid.kt`, `SxyprnWatched.kt` |
| `ui/navigation` (2) | `SxyprnHubConfig.kt`, `SxyprnNavHost.kt` |
| `ui/search` (1) | `SxyprnSearchScreen.kt` |
| `ui/settings` (1) | `SxyprnSettingsScreen.kt` |
| `ui/video` (3) | `SxyprnVideoPlayer.kt`, `SxyprnVideoScreen.kt`, `SxyprnVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `SxyprnHistoryRoute`, `SxyprnHomeRoute`, `SxyprnListRoute`, `SxyprnSearchRoute`, `SxyprnSettingsHubRoute`, `SxyprnSettingsRoute`, `SxyprnVideoRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoCode`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=yes, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: yes
- `SiteVideoGridLayout`: yes
- `SiteVideoMetaRow`: yes
- `SiteVideoInfoBox`: yes
- `SiteVideoTags`: yes
- `SiteVideoActionBar`: yes
- `SiteHistoryScreen`: yes
- `SiteHubConfig`: yes
- `LoginLockedScreen`: no
- `LoginLockedContent`: no
- `CloudflareManager`: no
- `SitePagedListViewModel`: no
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/SxyprnParser.kt`

Parser functions (first 18): `cleanTitle`, `parseVideoCard`, `parseVideoCards`, `parseListPage`, `digitSum`, `hostToken`, `decodeStreamPath`, `parseSources`, `durationSeconds`, `links`, `parseDetail`

Remote/repository files: `data/remote/SxyprnNetwork.kt`, `data/remote/SxyprnRepo.kt`, `data/remote/SxyprnService.kt`, `data/repository/SxyprnHistoryRepo.kt`, `data/repository/SxyprnHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/Sxyprn` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
