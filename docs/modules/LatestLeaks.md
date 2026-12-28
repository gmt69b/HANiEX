# LatestLeaks — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.LatestLeaks`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/LatestLeaks/common/LatestLeaksDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `LatestLeaks` · `SiteType.LATESTLEAKS` |
| Category / kind | `CREATOR` · Creator feed / posts |
| Default URLs | `"https://latestleaks.co"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"LatestLeaks"` / `"latestleaks"` (immutable) |
| Layout/player settings | — |
| Kotlin files | 31 |
| Strings | `strings_site_latestleaks.xml` — base 23, en 23, ja 23, zh-rCN 23 |
| Tests | `test/java/com/yenaly/han1meviewer/SitesHub/LatestLeaks/LatestLeaksParsingTest.kt` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `LatestLeaksConstants.kt`, `LatestLeaksDescriptor.kt`, `LatestLeaksImageLoader.kt`, `LatestLeaksSettings.kt` |
| `data/local` (3) | `LatestLeaksDatabase.kt`, `LatestLeaksHistoryDao.kt`, `LatestLeaksHistoryEntity.kt` |
| `data/model` (1) | `LatestLeaksModels.kt` |
| `data/parser` (1) | `LatestLeaksParser.kt` |
| `data/remote` (5) | `LatestLeaksExtractors.kt`, `LatestLeaksNetwork.kt`, `LatestLeaksRepo.kt`, `LatestLeaksService.kt`, `LatestLeaksStreamResolver.kt` |
| `data/repository` (2) | `LatestLeaksHistoryRepo.kt`, `LatestLeaksHistoryStore.kt` |
| `di` (1) | `LatestLeaksModule.kt` |
| `ui/history` (2) | `LatestLeaksHistoryScreen.kt`, `LatestLeaksHistoryViewModel.kt` |
| `ui/home` (5) | `LatestLeaksHomeScreen.kt`, `LatestLeaksListScreen.kt`, `LatestLeaksListViewModel.kt`, `LatestLeaksVideoGrid.kt`, `LatestLeaksWatched.kt` |
| `ui/navigation` (2) | `LatestLeaksHubConfig.kt`, `LatestLeaksNavHost.kt` |
| `ui/search` (1) | `LatestLeaksSearchScreen.kt` |
| `ui/settings` (1) | `LatestLeaksSettingsScreen.kt` |
| `ui/video` (3) | `LatestLeaksVideoPlayer.kt`, `LatestLeaksVideoScreen.kt`, `LatestLeaksVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `LatestLeaksHistoryRoute`, `LatestLeaksHomeRoute`, `LatestLeaksListRoute`, `LatestLeaksSearchRoute`, `LatestLeaksSettingsHubRoute`, `LatestLeaksSettingsRoute`, `LatestLeaksVideoRoute`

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

Parser files: `data/parser/LatestLeaksParser.kt`

Parser functions (first 18): `hostOf`, `matchesHost`, `isStreamHost`, `normalizeImageUrl`, `hasNext`, `parseCard`, `parseListPage`, `categoryTitle`, `parseCategories`, `parseTags`, `downloadHostLabel`, `downloadLabel`, `parseDownloads`, `parseEmbeds`, `parseRelated`, `parseDetail`

Remote/repository files: `data/remote/LatestLeaksExtractors.kt`, `data/remote/LatestLeaksNetwork.kt`, `data/remote/LatestLeaksRepo.kt`, `data/remote/LatestLeaksService.kt`, `data/remote/LatestLeaksStreamResolver.kt`, `data/repository/LatestLeaksHistoryRepo.kt`, `data/repository/LatestLeaksHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/LatestLeaks` at branch `feature` (2026-12-28).
- Existing tests listed in Snapshot; CI workflow runs debug APK compile, not unit tests.
- No module code changes recorded in this documentation pass unless noted above.
