# Thotvid — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Thotvid`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Thotvid/common/ThotvidDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Thotvid` · `SiteType.THOTVID` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://thotvid.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"Thotvid"` / `"thotvid"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 32 |
| Strings | `strings_site_thotvid.xml` — base 28, en 28, ja 28, zh-rCN 28 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `ThotvidConstants.kt`, `ThotvidDescriptor.kt`, `ThotvidImageLoader.kt`, `ThotvidSettings.kt` |
| `data/local` (3) | `ThotvidDatabase.kt`, `ThotvidHistoryDao.kt`, `ThotvidHistoryEntity.kt` |
| `data/model` (1) | `ThotvidModels.kt` |
| `data/parser` (1) | `ThotvidParser.kt` |
| `data/remote` (3) | `ThotvidNetwork.kt`, `ThotvidRepo.kt`, `ThotvidService.kt` |
| `data/repository` (2) | `ThotvidHistoryRepo.kt`, `ThotvidHistoryStore.kt` |
| `di` (1) | `ThotvidModule.kt` |
| `ui/entities` (3) | `ThotvidEntityGrid.kt`, `ThotvidEntityScreen.kt`, `ThotvidEntityViewModel.kt` |
| `ui/history` (2) | `ThotvidHistoryScreen.kt`, `ThotvidHistoryViewModel.kt` |
| `ui/home` (5) | `ThotvidHomeScreen.kt`, `ThotvidListScreen.kt`, `ThotvidListViewModel.kt`, `ThotvidVideoGrid.kt`, `ThotvidWatched.kt` |
| `ui/navigation` (2) | `ThotvidHubConfig.kt`, `ThotvidNavHost.kt` |
| `ui/search` (1) | `ThotvidSearchScreen.kt` |
| `ui/settings` (1) | `ThotvidSettingsScreen.kt` |
| `ui/video` (3) | `ThotvidVideoPlayer.kt`, `ThotvidVideoScreen.kt`, `ThotvidVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `ThotvidEntityRoute`, `ThotvidHistoryRoute`, `ThotvidHomeRoute`, `ThotvidListRoute`, `ThotvidSearchRoute`, `ThotvidSettingsHubRoute`, `ThotvidSettingsRoute`, `ThotvidVideoRoute`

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

Parser files: `data/parser/ThotvidParser.kt`

Parser functions (first 18): `pathOf`, `nextUrl`, `mainCards`, `parseListPage`, `parseVideoCard`, `parseEntityPage`, `decodePlayerSources`, `https`, `parseDetail`, `links`

Remote/repository files: `data/remote/ThotvidNetwork.kt`, `data/remote/ThotvidRepo.kt`, `data/remote/ThotvidService.kt`, `data/repository/ThotvidHistoryRepo.kt`, `data/repository/ThotvidHistoryStore.kt`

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

- Static inventory generated from `app/src/main/java/.../SitesHub/Thotvid` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
