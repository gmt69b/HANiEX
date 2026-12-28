# XXXTube — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.XXXTube`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/XXXTube/common/XXXTubeDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `X-X-X.tube` · `SiteType.XXXTUBE` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://x-x-x.tube"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `—` |
| Download folder / check-in key | `"XXXTube"` / `"xxxtube"` (immutable) |
| Layout/player settings | — |
| Kotlin files | 32 |
| Strings | `strings_site_xxxtube.xml` — base 28, en 28, ja 28, zh-rCN 28 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `XXXTubeConstants.kt`, `XXXTubeDescriptor.kt`, `XXXTubeImageLoader.kt`, `XXXTubeSettings.kt` |
| `data/local` (3) | `XXXTubeDatabase.kt`, `XXXTubeHistoryDao.kt`, `XXXTubeHistoryEntity.kt` |
| `data/model` (1) | `XXXTubeModels.kt` |
| `data/parser` (1) | `XXXTubeParser.kt` |
| `data/remote` (3) | `XXXTubeNetwork.kt`, `XXXTubeRepo.kt`, `XXXTubeService.kt` |
| `data/repository` (2) | `XXXTubeHistoryRepo.kt`, `XXXTubeHistoryStore.kt` |
| `di` (1) | `XXXTubeModule.kt` |
| `ui/entities` (3) | `XXXTubeEntityGrid.kt`, `XXXTubeEntityScreen.kt`, `XXXTubeEntityViewModel.kt` |
| `ui/history` (2) | `XXXTubeHistoryScreen.kt`, `XXXTubeHistoryViewModel.kt` |
| `ui/home` (5) | `XXXTubeHomeScreen.kt`, `XXXTubeListScreen.kt`, `XXXTubeListViewModel.kt`, `XXXTubeVideoGrid.kt`, `XXXTubeWatched.kt` |
| `ui/navigation` (2) | `XXXTubeHubConfig.kt`, `XXXTubeNavHost.kt` |
| `ui/search` (1) | `XXXTubeSearchScreen.kt` |
| `ui/settings` (1) | `XXXTubeSettingsScreen.kt` |
| `ui/video` (3) | `XXXTubeVideoPlayer.kt`, `XXXTubeVideoScreen.kt`, `XXXTubeVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `XXXTubeEntityRoute`, `XXXTubeHistoryRoute`, `XXXTubeHomeRoute`, `XXXTubeListRoute`, `XXXTubeSearchRoute`, `XXXTubeSettingsHubRoute`, `XXXTubeSettingsRoute`, `XXXTubeVideoRoute`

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

Parser files: `data/parser/XXXTubeParser.kt`

Parser functions (first 18): `nextUrl`, `pathOf`, `parseListPage`, `parseVideoCards`, `parseVideoCard`, `parseEntityPage`, `parseFlashvars`, `qualityLabel`, `buildSources`, `add`, `isoDurationSeconds`, `link`, `parseDetail`

Remote/repository files: `data/remote/XXXTubeNetwork.kt`, `data/remote/XXXTubeRepo.kt`, `data/remote/XXXTubeService.kt`, `data/repository/XXXTubeHistoryRepo.kt`, `data/repository/XXXTubeHistoryStore.kt`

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

- Static inventory generated from `app/src/main/java/.../SitesHub/XXXTube` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
