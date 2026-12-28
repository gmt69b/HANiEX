# HornySimp — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.HornySimp`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/HornySimp/common/HornySimpDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `HornySimp` · `SiteType.HORNYSIMP` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://hornysimp.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"HornySimp"` / `"hornysimp"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 33 |
| Strings | `strings_site_hornysimp.xml` — base 42, en 42, ja 5, zh-rCN 5 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `HornySimpConstants.kt`, `HornySimpDescriptor.kt`, `HornySimpImageLoader.kt`, `HornySimpSettings.kt` |
| `data/local` (3) | `HornySimpDatabase.kt`, `HornySimpHistoryDao.kt`, `HornySimpHistoryEntity.kt` |
| `data/model` (1) | `HornySimpModels.kt` |
| `data/parser` (1) | `HornySimpParser.kt` |
| `data/remote` (4) | `HornySimpNetwork.kt`, `HornySimpRepo.kt`, `HornySimpService.kt`, `HornySimpStreamResolver.kt` |
| `data/repository` (2) | `HornySimpHistoryRepo.kt`, `HornySimpHistoryStore.kt` |
| `di` (1) | `HornySimpModule.kt` |
| `ui/history` (2) | `HornySimpHistoryScreen.kt`, `HornySimpHistoryViewModel.kt` |
| `ui/home` (7) | `HornySimpHomeScreen.kt`, `HornySimpListScreen.kt`, `HornySimpListViewModel.kt`, `HornySimpModelsScreen.kt`, `HornySimpModelsViewModel.kt`, `HornySimpVideoGrid.kt`, `HornySimpWatched.kt` |
| `ui/navigation` (2) | `HornySimpHubConfig.kt`, `HornySimpNavHost.kt` |
| `ui/search` (2) | `HornySimpSearchScreen.kt`, `HornySimpSearchViewModel.kt` |
| `ui/settings` (1) | `HornySimpSettingsScreen.kt` |
| `ui/video` (3) | `HornySimpVideoPlayer.kt`, `HornySimpVideoScreen.kt`, `HornySimpVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `HornySimpHistoryRoute`, `HornySimpHomeRoute`, `HornySimpListRoute`, `HornySimpModelsRoute`, `HornySimpSearchRoute`, `HornySimpSettingsHubRoute`, `HornySimpSettingsRoute`, `HornySimpVideoRoute`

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

Parser files: `data/parser/HornySimpParser.kt`

Parser functions (first 18): `hasNext`, `currentPage`, `upscaleThumb`, `countOf`, `parseListPage`, `parseCard`, `parseModelHeader`, `parseModelsPage`, `parseSuggestions`, `link`, `parseEngagementData`, `parseEngagement`, `parseDetail`

Remote/repository files: `data/remote/HornySimpNetwork.kt`, `data/remote/HornySimpRepo.kt`, `data/remote/HornySimpService.kt`, `data/remote/HornySimpStreamResolver.kt`, `data/repository/HornySimpHistoryRepo.kt`, `data/repository/HornySimpHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- 37 base string key(s) missing from `values-ja` for `strings_site_hornysimp.xml` (Android falls back to default `values`).
- 37 base string key(s) missing from `values-zh-rCN` for `strings_site_hornysimp.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/HornySimp` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
