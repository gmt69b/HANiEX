# JavMost — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.JavMost`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/JavMost/common/JavMostDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `JavMost` · `SiteType.JAVMOST` |
| Category / kind | `JAV` · JAV video |
| Default URLs | `"https://www.javmost.ws"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `false` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"JavMost"` / `"javmost"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 29 |
| Strings | `strings_site_javmost.xml` — base 34, en 34, ja 34, zh-rCN 34 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `JavMostConstants.kt`, `JavMostDescriptor.kt`, `JavMostImageLoader.kt`, `JavMostSettings.kt` |
| `data/local` (3) | `JavMostDatabase.kt`, `JavMostHistoryDao.kt`, `JavMostHistoryEntity.kt` |
| `data/model` (1) | `JavMostModels.kt` |
| `data/parser` (1) | `JavMostParser.kt` |
| `data/remote` (4) | `JavMostNetwork.kt`, `JavMostRepo.kt`, `JavMostService.kt`, `JavMostStreamResolver.kt` |
| `data/repository` (2) | `JavMostHistoryRepo.kt`, `JavMostHistoryStore.kt` |
| `di` (1) | `JavMostModule.kt` |
| `ui/history` (2) | `JavMostHistoryScreen.kt`, `JavMostHistoryViewModel.kt` |
| `ui/home` (4) | `JavMostHomeScreen.kt`, `JavMostListScreen.kt`, `JavMostListViewModel.kt`, `JavMostVideoGrid.kt` |
| `ui/navigation` (2) | `JavMostHubConfig.kt`, `JavMostNavHost.kt` |
| `ui/search` (1) | `JavMostSearchScreen.kt` |
| `ui/settings` (1) | `JavMostSettingsScreen.kt` |
| `ui/video` (3) | `JavMostVideoPlayer.kt`, `JavMostVideoScreen.kt`, `JavMostVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `JavMostHistoryRoute`, `JavMostHomeRoute`, `JavMostListRoute`, `JavMostSearchRoute`, `JavMostSettingsHubRoute`, `JavMostSettingsRoute`, `JavMostVideoRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoCode`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=no, drawer sections=yes.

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

Parser files: `data/parser/JavMostParser.kt`

Parser functions (first 18): `extractJavCode`, `extractCode`, `isVideoUrl`, `parseListPage`, `parseCard`, `parseJsonPage`, `linkFor`, `parseDetail`, `linksOf`, `parseServers`

Remote/repository files: `data/remote/JavMostNetwork.kt`, `data/remote/JavMostRepo.kt`, `data/remote/JavMostService.kt`, `data/remote/JavMostStreamResolver.kt`, `data/repository/JavMostHistoryRepo.kt`, `data/repository/JavMostHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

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

- Static inventory generated from `app/src/main/java/.../SitesHub/JavMost` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
