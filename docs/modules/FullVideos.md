# FullVideos — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.FullVideos`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/FullVideos/common/FullVideosDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `FullVideos` · `SiteType.FULLVIDEOS` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://www.fullvideos.to"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"FullVideos"` / `"fullvideos"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 31 |
| Strings | `strings_site_fullvideos.xml` — base 28, en 28, ja 0, zh-rCN 0 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `FullVideosConstants.kt`, `FullVideosDescriptor.kt`, `FullVideosImageLoader.kt`, `FullVideosSettings.kt` |
| `data/local` (3) | `FullVideosDatabase.kt`, `FullVideosHistoryDao.kt`, `FullVideosHistoryEntity.kt` |
| `data/model` (1) | `FullVideosModels.kt` |
| `data/parser` (1) | `FullVideosParser.kt` |
| `data/remote` (3) | `FullVideosNetwork.kt`, `FullVideosRepo.kt`, `FullVideosService.kt` |
| `data/repository` (2) | `FullVideosHistoryRepo.kt`, `FullVideosHistoryStore.kt` |
| `di` (1) | `FullVideosModule.kt` |
| `ui/history` (2) | `FullVideosHistoryScreen.kt`, `FullVideosHistoryViewModel.kt` |
| `ui/home` (6) | `FullVideosBrowseScreen.kt`, `FullVideosEntityViewModel.kt`, `FullVideosHomeScreen.kt`, `FullVideosListScreen.kt`, `FullVideosListViewModel.kt`, `FullVideosVideoGrid.kt` |
| `ui/navigation` (2) | `FullVideosHubConfig.kt`, `FullVideosNavHost.kt` |
| `ui/pages` (1) | `FullVideosPagesScreen.kt` |
| `ui/search` (1) | `FullVideosSearchScreen.kt` |
| `ui/settings` (1) | `FullVideosSettingsScreen.kt` |
| `ui/video` (3) | `FullVideosVideoPlayer.kt`, `FullVideosVideoScreen.kt`, `FullVideosVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `FullVideosBrowseRoute`, `FullVideosHistoryRoute`, `FullVideosHomeRoute`, `FullVideosListRoute`, `FullVideosSearchRoute`, `FullVideosSettingsHubRoute`, `FullVideosSettingsRoute`, `FullVideosVideoRoute`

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
- `SitePagedListViewModel`: yes
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/FullVideosParser.kt`

Parser functions (first 18): `hasNext`, `parseListPage`, `parseCard`, `entityPath`, `parseCategories`, `parseModels`, `parseSites`, `link`, `parseDetail`

Remote/repository files: `data/remote/FullVideosNetwork.kt`, `data/remote/FullVideosRepo.kt`, `data/remote/FullVideosService.kt`, `data/repository/FullVideosHistoryRepo.kt`, `data/repository/FullVideosHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- 28 base string key(s) missing from `values-ja` for `strings_site_fullvideos.xml` (Android falls back to default `values`).
- 28 base string key(s) missing from `values-zh-rCN` for `strings_site_fullvideos.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/FullVideos` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
