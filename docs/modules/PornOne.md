# PornOne — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.PornOne`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/PornOne/common/PornOneDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `PornOne` · `SiteType.PORNONE` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://pornone.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"PornOne"` / `"pornone"` (immutable) |
| Layout/player settings | shortsCardSetting=false |
| Kotlin files | 33 |
| Strings | `strings_site_pornone.xml` — base 29, en 29, ja 29, zh-rCN 29 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `PornOneConstants.kt`, `PornOneDescriptor.kt`, `PornOneImageLoader.kt`, `PornOneSettings.kt` |
| `data/local` (3) | `PornOneDatabase.kt`, `PornOneHistoryDao.kt`, `PornOneHistoryEntity.kt` |
| `data/model` (1) | `PornOneModels.kt` |
| `data/parser` (1) | `PornOneParser.kt` |
| `data/remote` (3) | `PornOneNetwork.kt`, `PornOneRepo.kt`, `PornOneService.kt` |
| `data/repository` (2) | `PornOneHistoryRepo.kt`, `PornOneHistoryStore.kt` |
| `di` (1) | `PornOneModule.kt` |
| `ui/entities` (3) | `PornOneEntityGrid.kt`, `PornOneEntityScreen.kt`, `PornOneEntityViewModel.kt` |
| `ui/history` (2) | `PornOneHistoryScreen.kt`, `PornOneHistoryViewModel.kt` |
| `ui/home` (5) | `PornOneHomeScreen.kt`, `PornOneListScreen.kt`, `PornOneListViewModel.kt`, `PornOneVideoGrid.kt`, `PornOneWatched.kt` |
| `ui/navigation` (2) | `PornOneHubConfig.kt`, `PornOneNavHost.kt` |
| `ui/search` (1) | `PornOneSearchScreen.kt` |
| `ui/settings` (1) | `PornOneSettingsScreen.kt` |
| `ui/shorts` (1) | `PornOneShortsScreen.kt` |
| `ui/video` (3) | `PornOneVideoPlayer.kt`, `PornOneVideoScreen.kt`, `PornOneVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `PornOneEntityRoute`, `PornOneHistoryRoute`, `PornOneHomeRoute`, `PornOneListRoute`, `PornOneSearchRoute`, `PornOneSettingsHubRoute`, `PornOneSettingsRoute`, `PornOneShortsRoute`, `PornOneVideoRoute`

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
- `SiteShortsPlayer`: yes

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/PornOneParser.kt`

Parser functions (first 18): `parse`, `nextUrl`, `numberedNextUrl`, `pathOf`, `parseListPage`, `parseVideoCards`, `parseVideoCard`, `parseEntityPage`, `isoDurationSeconds`, `sources`, `relatedFromScript`, `parseDetail`, `links`, `arrayAt`, `parseShorts`

Remote/repository files: `data/remote/PornOneNetwork.kt`, `data/remote/PornOneRepo.kt`, `data/remote/PornOneService.kt`, `data/repository/PornOneHistoryRepo.kt`, `data/repository/PornOneHistoryStore.kt`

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

- Static inventory generated from `app/src/main/java/.../SitesHub/PornOne` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
