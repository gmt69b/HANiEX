# Coomer — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Coomer`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Coomer/common/CoomerDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Coomer` · `SiteType.COOMER` |
| Category / kind | `CREATOR` · Creator feed / posts |
| Default URLs | `"https://coomerfans.com"` |
| Cloudflare fronted flag / cloudflare package | `false` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"Coomer"` / `"coomer"` (immutable) |
| Layout/player settings | gridColumnsSetting=false, cardDetailSetting=false, imageSetting=true, imageCardSetting=true, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 31 |
| Strings | `strings_site_coomer.xml` — base 30, en 30, ja 30, zh-rCN 30 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (5) | `CoomerConstants.kt`, `CoomerDescriptor.kt`, `CoomerImageLoader.kt`, `CoomerSettings.kt`, `CoomerThumbFallback.kt` |
| `data/local` (3) | `CoomerDatabase.kt`, `CoomerHistoryDao.kt`, `CoomerHistoryEntity.kt` |
| `data/model` (1) | `CoomerModels.kt` |
| `data/parser` (1) | `CoomerParser.kt` |
| `data/remote` (3) | `CoomerNetwork.kt`, `CoomerRepo.kt`, `CoomerService.kt` |
| `data/repository` (2) | `CoomerHistoryRepo.kt`, `CoomerHistoryStore.kt` |
| `di` (1) | `CoomerModule.kt` |
| `ui/history` (2) | `CoomerHistoryScreen.kt`, `CoomerHistoryViewModel.kt` |
| `ui/home` (1) | `CoomerHomeScreen.kt` |
| `ui/list` (3) | `CoomerCardGrid.kt`, `CoomerListScreen.kt`, `CoomerListViewModel.kt` |
| `ui/navigation` (2) | `CoomerHubConfig.kt`, `CoomerNavHost.kt` |
| `ui/post` (5) | `CoomerPhotoViewer.kt`, `CoomerPhotosScreen.kt`, `CoomerPostScreen.kt`, `CoomerPostViewModel.kt`, `CoomerVideoPlayer.kt` |
| `ui/search` (1) | `CoomerSearchScreen.kt` |
| `ui/settings` (1) | `CoomerSettingsScreen.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `CoomerHistoryRoute`, `CoomerHomeRoute`, `CoomerListRoute`, `CoomerPhotosRoute`, `CoomerPostRoute`, `CoomerSearchRoute`, `CoomerSettingsHubRoute`, `CoomerSettingsRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `slug`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=yes, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: yes
- `SiteVideoGridLayout`: no
- `SiteVideoMetaRow`: yes
- `SiteVideoInfoBox`: yes
- `SiteVideoTags`: no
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

Parser files: `data/parser/CoomerParser.kt`

Parser functions (first 18): `clean`, `pathOf`, `dateOf`, `imgUrl`, `postCover`, `parseCreatorTile`, `parseCreatorTiles`, `parsePostTiles`, `parsePostBlocks`, `nextUrl`, `parseListPage`, `parseDetail`

Remote/repository files: `data/remote/CoomerNetwork.kt`, `data/remote/CoomerRepo.kt`, `data/remote/CoomerService.kt`, `data/repository/CoomerHistoryRepo.kt`, `data/repository/CoomerHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/Coomer` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
