# FuckingSession — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.FuckingSession`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/FuckingSession/common/FuckingSessionDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `FuckingSession` · `SiteType.FUCKINGSESSION` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://fuckingsession.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"FuckingSession"` / `"fuckingsession"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 32 |
| Strings | `strings_site_fuckingsession.xml` — base 31, en 31, ja 0, zh-rCN 0 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (5) | `FuckingSessionConstants.kt`, `FuckingSessionDescriptor.kt`, `FuckingSessionHosts.kt`, `FuckingSessionImageLoader.kt`, `FuckingSessionSettings.kt` |
| `data/local` (3) | `FuckingSessionDatabase.kt`, `FuckingSessionHistoryDao.kt`, `FuckingSessionHistoryEntity.kt` |
| `data/model` (1) | `FuckingSessionModels.kt` |
| `data/parser` (1) | `FuckingSessionParser.kt` |
| `data/remote` (5) | `FuckingSessionExtractors.kt`, `FuckingSessionNetwork.kt`, `FuckingSessionRepo.kt`, `FuckingSessionService.kt`, `FuckingSessionStreamResolver.kt` |
| `data/repository` (2) | `FuckingSessionHistoryRepo.kt`, `FuckingSessionHistoryStore.kt` |
| `di` (1) | `FuckingSessionModule.kt` |
| `ui/history` (2) | `FuckingSessionHistoryScreen.kt`, `FuckingSessionHistoryViewModel.kt` |
| `ui/home` (5) | `FuckingSessionHomeScreen.kt`, `FuckingSessionListScreen.kt`, `FuckingSessionListViewModel.kt`, `FuckingSessionVideoGrid.kt`, `FuckingSessionWatched.kt` |
| `ui/navigation` (2) | `FuckingSessionHubConfig.kt`, `FuckingSessionNavHost.kt` |
| `ui/search` (1) | `FuckingSessionSearchScreen.kt` |
| `ui/settings` (1) | `FuckingSessionSettingsScreen.kt` |
| `ui/video` (3) | `FuckingSessionVideoPlayer.kt`, `FuckingSessionVideoScreen.kt`, `FuckingSessionVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `FuckingSessionHistoryRoute`, `FuckingSessionHomeRoute`, `FuckingSessionListRoute`, `FuckingSessionSearchRoute`, `FuckingSessionSettingsHubRoute`, `FuckingSessionSettingsRoute`, `FuckingSessionVideoRoute`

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

Parser files: `data/parser/FuckingSessionParser.kt`

Parser functions (first 18): `hasNext`, `parseListPage`, `parseCard`, `link`, `parseDetail`

Remote/repository files: `data/remote/FuckingSessionExtractors.kt`, `data/remote/FuckingSessionNetwork.kt`, `data/remote/FuckingSessionRepo.kt`, `data/remote/FuckingSessionService.kt`, `data/remote/FuckingSessionStreamResolver.kt`, `data/repository/FuckingSessionHistoryRepo.kt`, `data/repository/FuckingSessionHistoryStore.kt`

Auth/account files: `common/FuckingSessionConstants.kt`, `common/FuckingSessionHosts.kt`, `common/FuckingSessionImageLoader.kt`, `common/FuckingSessionSettings.kt`, `data/local/FuckingSessionDatabase.kt`, `data/local/FuckingSessionHistoryDao.kt`, `data/local/FuckingSessionHistoryEntity.kt`, `data/model/FuckingSessionModels.kt`, `data/parser/FuckingSessionParser.kt`, `data/remote/FuckingSessionExtractors.kt`, `data/remote/FuckingSessionNetwork.kt`, `data/remote/FuckingSessionRepo.kt`, `data/remote/FuckingSessionService.kt`, `data/remote/FuckingSessionStreamResolver.kt`, `data/repository/FuckingSessionHistoryRepo.kt`, `data/repository/FuckingSessionHistoryStore.kt`, `di/FuckingSessionModule.kt`, `ui/history/FuckingSessionHistoryScreen.kt`, `ui/history/FuckingSessionHistoryViewModel.kt`, `ui/home/FuckingSessionHomeScreen.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- 31 base string key(s) missing from `values-ja` for `strings_site_fuckingsession.xml` (Android falls back to default `values`).
- 31 base string key(s) missing from `values-zh-rCN` for `strings_site_fuckingsession.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/FuckingSession` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
