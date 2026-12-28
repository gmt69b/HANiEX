# AzNude — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.AzNude`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/AzNude/common/AzNudeDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `AZNude` · `SiteType.AZNUDE` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://www.aznude.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"AZNude"` / `"aznude"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 30 |
| Strings | `strings_site_aznude.xml` — base 29, en 29, ja 29, zh-rCN 29 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `AzNudeConstants.kt`, `AzNudeDescriptor.kt`, `AzNudeImageLoader.kt`, `AzNudeSettings.kt` |
| `data/local` (3) | `AzNudeDatabase.kt`, `AzNudeHistoryDao.kt`, `AzNudeHistoryEntity.kt` |
| `data/model` (1) | `AzNudeModels.kt` |
| `data/parser` (1) | `AzNudeParser.kt` |
| `data/remote` (3) | `AzNudeNetwork.kt`, `AzNudeRepo.kt`, `AzNudeService.kt` |
| `data/repository` (2) | `AzNudeHistoryRepo.kt`, `AzNudeHistoryStore.kt` |
| `di` (1) | `AzNudeModule.kt` |
| `ui/history` (2) | `AzNudeHistoryScreen.kt`, `AzNudeHistoryViewModel.kt` |
| `ui/home` (6) | `AzNudeCategoriesScreen.kt`, `AzNudeHomeScreen.kt`, `AzNudeListScreen.kt`, `AzNudeListViewModel.kt`, `AzNudeVideoGrid.kt`, `AzNudeWatched.kt` |
| `ui/navigation` (2) | `AzNudeHubConfig.kt`, `AzNudeNavHost.kt` |
| `ui/search` (1) | `AzNudeSearchScreen.kt` |
| `ui/settings` (1) | `AzNudeSettingsScreen.kt` |
| `ui/video` (3) | `AzNudeVideoPlayer.kt`, `AzNudeVideoScreen.kt`, `AzNudeVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `AzNudeCategoriesRoute`, `AzNudeHistoryRoute`, `AzNudeHomeRoute`, `AzNudeListRoute`, `AzNudeSearchRoute`, `AzNudeSettingsHubRoute`, `AzNudeSettingsRoute`, `AzNudeVideoRoute`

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

Parser files: `data/parser/AzNudeParser.kt`

Parser functions (first 18): `clean`, `isNotFound`, `hasNext`, `parseListPage`, `parseVideoCards`, `parseVideoCard`, `parseVerticalCards`, `parseCategories`, `linkOf`, `parseSources`, `parseDetail`

Remote/repository files: `data/remote/AzNudeNetwork.kt`, `data/remote/AzNudeRepo.kt`, `data/remote/AzNudeService.kt`, `data/repository/AzNudeHistoryRepo.kt`, `data/repository/AzNudeHistoryStore.kt`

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

- Static inventory generated from `app/src/main/java/.../SitesHub/AzNude` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
