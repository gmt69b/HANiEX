# Cosplayboobs — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Cosplayboobs`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Cosplayboobs/common/CosplayboobsDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Cosplayboobs` · `SiteType.COSPLAYBOOBS` |
| Category / kind | `COSPLAY` · Cosplay media |
| Default URLs | `"https://cosplayboobs.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"Cosplayboobs"` / `"cosplayboobs"` (immutable) |
| Layout/player settings | gridColumnsSetting=false, cardDetailSetting=false, imageSetting=true, imageCardSetting=true, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 32 |
| Strings | `strings_site_cosplayboobs.xml` — base 34, en 34, ja 2, zh-rCN 2 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `CosplayboobsConstants.kt`, `CosplayboobsDescriptor.kt`, `CosplayboobsImageLoader.kt`, `CosplayboobsSettings.kt` |
| `data/local` (3) | `CosplayboobsDatabase.kt`, `CosplayboobsHistoryDao.kt`, `CosplayboobsHistoryEntity.kt` |
| `data/model` (1) | `CosplayboobsModels.kt` |
| `data/parser` (1) | `CosplayboobsParser.kt` |
| `data/remote` (4) | `CosplayboobsNetwork.kt`, `CosplayboobsRepo.kt`, `CosplayboobsService.kt`, `CosplayboobsStreamResolver.kt` |
| `data/repository` (2) | `CosplayboobsHistoryRepo.kt`, `CosplayboobsHistoryStore.kt` |
| `di` (1) | `CosplayboobsModule.kt` |
| `ui/browse` (1) | `CosplayboobsBrowseScreen.kt` |
| `ui/history` (2) | `CosplayboobsHistoryScreen.kt`, `CosplayboobsHistoryViewModel.kt` |
| `ui/home` (1) | `CosplayboobsHomeScreen.kt` |
| `ui/list` (3) | `CosplayboobsCardGrid.kt`, `CosplayboobsListScreen.kt`, `CosplayboobsListViewModel.kt` |
| `ui/navigation` (2) | `CosplayboobsHubConfig.kt`, `CosplayboobsNavHost.kt` |
| `ui/post` (5) | `CosplayboobsPhotoViewer.kt`, `CosplayboobsPhotosScreen.kt`, `CosplayboobsPostScreen.kt`, `CosplayboobsPostViewModel.kt`, `CosplayboobsVideoPlayer.kt` |
| `ui/search` (1) | `CosplayboobsSearchScreen.kt` |
| `ui/settings` (1) | `CosplayboobsSettingsScreen.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `CosplayboobsHistoryRoute`, `CosplayboobsHomeRoute`, `CosplayboobsListRoute`, `CosplayboobsPhotosRoute`, `CosplayboobsPostRoute`, `CosplayboobsSearchRoute`, `CosplayboobsSettingsHubRoute`, `CosplayboobsSettingsRoute`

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

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/CosplayboobsParser.kt`

Parser functions (first 18): `clean`, `absolute`, `baseUri`, `backgroundUrl`, `stripQuery`, `decodeSegment`, `termOfHref`, `parseCategoryMenu`, `idFromHref`, `albumCard`, `videoCard`, `collectCards`, `nextUrl`, `parseListPage`, `jsString`, `jsNumber`, `parseDetail`, `parsePhotoChunk`

Remote/repository files: `data/remote/CosplayboobsNetwork.kt`, `data/remote/CosplayboobsRepo.kt`, `data/remote/CosplayboobsService.kt`, `data/remote/CosplayboobsStreamResolver.kt`, `data/repository/CosplayboobsHistoryRepo.kt`, `data/repository/CosplayboobsHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- 32 base string key(s) missing from `values-ja` for `strings_site_cosplayboobs.xml` (Android falls back to default `values`).
- 32 base string key(s) missing from `values-zh-rCN` for `strings_site_cosplayboobs.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/Cosplayboobs` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
