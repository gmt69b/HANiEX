# Coser — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Coser`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Coser/common/CoserDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Coser` · `SiteType.COSER` |
| Category / kind | `COSPLAY` · Cosplay media |
| Default URLs | `"https://coser.tv"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"Coser"` / `"coser"` (immutable) |
| Layout/player settings | gridColumnsSetting=false, cardDetailSetting=false, imageSetting=true, imageCardSetting=true, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 34 |
| Strings | `strings_site_coser.xml` — base 38, en 38, ja 0, zh-rCN 0 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `CoserConstants.kt`, `CoserDescriptor.kt`, `CoserImageLoader.kt`, `CoserSettings.kt` |
| `data/local` (3) | `CoserDatabase.kt`, `CoserHistoryDao.kt`, `CoserHistoryEntity.kt` |
| `data/model` (1) | `CoserModels.kt` |
| `data/parser` (1) | `CoserParser.kt` |
| `data/remote` (6) | `CoserNetwork.kt`, `CoserRepo.kt`, `CoserService.kt`, `CoserStreamResolver.kt`, `CoserStreamVerifyActivity.kt`, `CoserWebSniffer.kt` |
| `data/repository` (2) | `CoserHistoryRepo.kt`, `CoserHistoryStore.kt` |
| `di` (1) | `CoserModule.kt` |
| `ui/history` (2) | `CoserHistoryScreen.kt`, `CoserHistoryViewModel.kt` |
| `ui/home` (1) | `CoserHomeScreen.kt` |
| `ui/list` (4) | `CoserCardGrid.kt`, `CoserFilterBar.kt`, `CoserListScreen.kt`, `CoserListViewModel.kt` |
| `ui/navigation` (2) | `CoserHubConfig.kt`, `CoserNavHost.kt` |
| `ui/post` (5) | `CoserPhotoViewer.kt`, `CoserPhotosScreen.kt`, `CoserPostScreen.kt`, `CoserPostViewModel.kt`, `CoserVideoPlayer.kt` |
| `ui/search` (1) | `CoserSearchScreen.kt` |
| `ui/settings` (1) | `CoserSettingsScreen.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `CoserHistoryRoute`, `CoserHomeRoute`, `CoserListRoute`, `CoserPhotosRoute`, `CoserPostRoute`, `CoserSearchRoute`, `CoserSettingsHubRoute`, `CoserSettingsRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `slug`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=yes, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: yes
- `SiteVideoGridLayout`: no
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
- `SitePhotoViewer`: yes
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

URL literals in constants: `https://coser.tv`, `https://coser.tv/`

Parser files: `data/parser/CoserParser.kt`

Parser functions (first 18): `clean`, `pathOf`, `slugOfHref`, `coverOf`, `parseCard`, `parseCards`, `parseSeriesTerms`, `nextUrl`, `parseListPage`, `parseHome`, `termsOf`, `orderMirrors`, `parseVideos`, `parsePhotos`, `parseDetail`

Remote/repository files: `data/remote/CoserNetwork.kt`, `data/remote/CoserRepo.kt`, `data/remote/CoserService.kt`, `data/remote/CoserStreamResolver.kt`, `data/remote/CoserStreamVerifyActivity.kt`, `data/remote/CoserWebSniffer.kt`, `data/repository/CoserHistoryRepo.kt`, `data/repository/CoserHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- 38 base string key(s) missing from `values-ja` for `strings_site_coser.xml` (Android falls back to default `values`).
- 38 base string key(s) missing from `values-zh-rCN` for `strings_site_coser.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/Coser` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
