# XFetish — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.XFetish`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/XFetish/common/XFetishDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `X-Fetish` · `SiteType.XFETISH` |
| Category / kind | `FETISH` · Fetish video |
| Default URLs | `"https://x-fetish.tube"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"XFetish"` / `"xfetish"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 35 |
| Strings | `strings_site_xfetish.xml` — base 31, en 31, ja 31, zh-rCN 31 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `XFetishConstants.kt`, `XFetishDescriptor.kt`, `XFetishImageLoader.kt`, `XFetishSettings.kt` |
| `data/local` (3) | `XFetishDatabase.kt`, `XFetishHistoryDao.kt`, `XFetishHistoryEntity.kt` |
| `data/model` (1) | `XFetishModels.kt` |
| `data/parser` (1) | `XFetishParser.kt` |
| `data/remote` (3) | `XFetishNetwork.kt`, `XFetishRepo.kt`, `XFetishService.kt` |
| `data/repository` (2) | `XFetishHistoryRepo.kt`, `XFetishHistoryStore.kt` |
| `di` (1) | `XFetishModule.kt` |
| `ui/album` (3) | `XFetishAlbumScreen.kt`, `XFetishAlbumViewModel.kt`, `XFetishPhotoViewer.kt` |
| `ui/entities` (3) | `XFetishEntityGrid.kt`, `XFetishEntityScreen.kt`, `XFetishEntityViewModel.kt` |
| `ui/history` (2) | `XFetishHistoryScreen.kt`, `XFetishHistoryViewModel.kt` |
| `ui/home` (5) | `XFetishHomeScreen.kt`, `XFetishListScreen.kt`, `XFetishListViewModel.kt`, `XFetishVideoGrid.kt`, `XFetishWatched.kt` |
| `ui/navigation` (2) | `XFetishHubConfig.kt`, `XFetishNavHost.kt` |
| `ui/search` (1) | `XFetishSearchScreen.kt` |
| `ui/settings` (1) | `XFetishSettingsScreen.kt` |
| `ui/video` (3) | `XFetishVideoPlayer.kt`, `XFetishVideoScreen.kt`, `XFetishVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `XFetishAlbumRoute`, `XFetishEntityRoute`, `XFetishHistoryRoute`, `XFetishHomeRoute`, `XFetishListRoute`, `XFetishSearchRoute`, `XFetishSettingsHubRoute`, `XFetishSettingsRoute`, `XFetishVideoRoute`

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
- `SitePhotoViewer`: yes
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/XFetishParser.kt`

Parser functions (first 18): `pathOf`, `nextUrl`, `parseListPage`, `parseVideoCard`, `parseEntityCard`, `parseEntityPage`, `https`, `isoSeconds`, `jsonLdField`, `playerSources`, `source`, `linksIn`, `infoValue`, `parseDetail`, `photoLinks`, `parseAlbumChunk`, `parseAlbum`

Remote/repository files: `data/remote/XFetishNetwork.kt`, `data/remote/XFetishRepo.kt`, `data/remote/XFetishService.kt`, `data/repository/XFetishHistoryRepo.kt`, `data/repository/XFetishHistoryStore.kt`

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

- Static inventory generated from `app/src/main/java/.../SitesHub/XFetish` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
