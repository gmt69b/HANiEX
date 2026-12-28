# BestBondageVideos — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.BestBondageVideos`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/BestBondageVideos/common/BestBondageVideosDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `BestBondageVideos` · `SiteType.BESTBONDAGEVIDEOS` |
| Category / kind | `FETISH` · Fetish video |
| Default URLs | `"https://bestbondagevideos.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"BestBondageVideos"` / `"bestbondagevideos"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 31 |
| Strings | `strings_site_bestbondagevideos.xml` — base 25, en 25, ja 1, zh-rCN 1 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `BestBondageVideosConstants.kt`, `BestBondageVideosDescriptor.kt`, `BestBondageVideosImageLoader.kt`, `BestBondageVideosSettings.kt` |
| `data/local` (3) | `BestBondageVideosDatabase.kt`, `BestBondageVideosHistoryDao.kt`, `BestBondageVideosHistoryEntity.kt` |
| `data/model` (1) | `BestBondageVideosModels.kt` |
| `data/parser` (1) | `BestBondageVideosParser.kt` |
| `data/remote` (4) | `BestBondageVideosNetwork.kt`, `BestBondageVideosRepo.kt`, `BestBondageVideosService.kt`, `BestBondageVideosStreamResolver.kt` |
| `data/repository` (2) | `BestBondageVideosHistoryRepo.kt`, `BestBondageVideosHistoryStore.kt` |
| `di` (1) | `BestBondageVideosModule.kt` |
| `ui/history` (2) | `BestBondageVideosHistoryScreen.kt`, `BestBondageVideosHistoryViewModel.kt` |
| `ui/home` (6) | `BestBondageVideosHomeScreen.kt`, `BestBondageVideosListScreen.kt`, `BestBondageVideosListViewModel.kt`, `BestBondageVideosTagsScreen.kt`, `BestBondageVideosVideoGrid.kt`, `BestBondageVideosWatched.kt` |
| `ui/navigation` (2) | `BestBondageVideosHubConfig.kt`, `BestBondageVideosNavHost.kt` |
| `ui/search` (1) | `BestBondageVideosSearchScreen.kt` |
| `ui/settings` (1) | `BestBondageVideosSettingsScreen.kt` |
| `ui/video` (3) | `BestBondageVideosVideoPlayer.kt`, `BestBondageVideosVideoScreen.kt`, `BestBondageVideosVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `BestBondageVideosHistoryRoute`, `BestBondageVideosHomeRoute`, `BestBondageVideosListRoute`, `BestBondageVideosSearchRoute`, `BestBondageVideosSettingsHubRoute`, `BestBondageVideosSettingsRoute`, `BestBondageVideosTagsRoute`, `BestBondageVideosVideoRoute`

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

Parser files: `data/parser/BestBondageVideosParser.kt`

Parser functions (first 18): `hasNext`, `clockToSeconds`, `isoToSeconds`, `parseListPage`, `parseCard`, `link`, `parseDetail`

Remote/repository files: `data/remote/BestBondageVideosNetwork.kt`, `data/remote/BestBondageVideosRepo.kt`, `data/remote/BestBondageVideosService.kt`, `data/remote/BestBondageVideosStreamResolver.kt`, `data/repository/BestBondageVideosHistoryRepo.kt`, `data/repository/BestBondageVideosHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- 24 base string key(s) missing from `values-ja` for `strings_site_bestbondagevideos.xml` (Android falls back to default `values`).
- 24 base string key(s) missing from `values-zh-rCN` for `strings_site_bestbondagevideos.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/BestBondageVideos` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
