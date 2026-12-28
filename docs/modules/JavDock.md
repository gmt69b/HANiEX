# JavDock — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.JavDock`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/JavDock/common/JavDockDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `JavDock` · `SiteType.JAVDOCK` |
| Category / kind | `JAV` · JAV video |
| Default URLs | `"https://www.javdock.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"JavDock"` / `"javdock"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 35 |
| Strings | `strings_site_javdock.xml` — base 28, en 28, ja 28, zh-rCN 28 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `JavDockConstants.kt`, `JavDockDescriptor.kt`, `JavDockImageLoader.kt`, `JavDockSettings.kt` |
| `data/local` (3) | `JavDockDatabase.kt`, `JavDockHistoryDao.kt`, `JavDockHistoryEntity.kt` |
| `data/model` (1) | `JavDockModels.kt` |
| `data/parser` (1) | `JavDockParser.kt` |
| `data/remote` (6) | `JavDockNetwork.kt`, `JavDockPlayerCodec.kt`, `JavDockRepo.kt`, `JavDockService.kt`, `JavDockStreamResolver.kt`, `JavDockWebSniffer.kt` |
| `data/repository` (2) | `JavDockHistoryRepo.kt`, `JavDockHistoryStore.kt` |
| `di` (1) | `JavDockModule.kt` |
| `ui/entities` (3) | `JavDockEntityGrid.kt`, `JavDockEntityScreen.kt`, `JavDockEntityViewModel.kt` |
| `ui/history` (2) | `JavDockHistoryScreen.kt`, `JavDockHistoryViewModel.kt` |
| `ui/home` (5) | `JavDockHomeScreen.kt`, `JavDockListScreen.kt`, `JavDockListViewModel.kt`, `JavDockVideoGrid.kt`, `JavDockWatched.kt` |
| `ui/navigation` (2) | `JavDockHubConfig.kt`, `JavDockNavHost.kt` |
| `ui/search` (1) | `JavDockSearchScreen.kt` |
| `ui/settings` (1) | `JavDockSettingsScreen.kt` |
| `ui/video` (3) | `JavDockVideoPlayer.kt`, `JavDockVideoScreen.kt`, `JavDockVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `JavDockEntityRoute`, `JavDockHistoryRoute`, `JavDockHomeRoute`, `JavDockListRoute`, `JavDockSearchRoute`, `JavDockSettingsHubRoute`, `JavDockSettingsRoute`, `JavDockVideoRoute`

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
- `SitePagedListViewModel`: no
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

URL literals in constants: `https://video.javdock.com`

Parser files: `data/parser/JavDockParser.kt`

Parser functions (first 18): `nextUrl`, `parseListPage`, `parseVideoCards`, `parseVideoCard`, `parseEntityPage`, `durationSeconds`, `link`, `infoRow`, `parseDetail`, `linksOf`

Remote/repository files: `data/remote/JavDockNetwork.kt`, `data/remote/JavDockPlayerCodec.kt`, `data/remote/JavDockRepo.kt`, `data/remote/JavDockService.kt`, `data/remote/JavDockStreamResolver.kt`, `data/remote/JavDockWebSniffer.kt`, `data/repository/JavDockHistoryRepo.kt`, `data/repository/JavDockHistoryStore.kt`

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

- Static inventory generated from `app/src/main/java/.../SitesHub/JavDock` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
