# Blinkgirl — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Blinkgirl`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Blinkgirl/common/BlinkgirlDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Blinkgirl` · `SiteType.BLINKGIRL` |
| Category / kind | `GALLERY_COSPLAY` · Gallery / photo album |
| Default URLs | `"https://blinkgirl.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `false` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"Blinkgirl"` / `"blinkgirl"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=false, imageSetting=true, imageCardSetting=true, shortsCardSetting=false, playerSettings=false |
| Kotlin files | 29 |
| Strings | `strings_site_blinkgirl.xml` — base 14, en 14, ja 3, zh-rCN 3 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `BlinkgirlConstants.kt`, `BlinkgirlDescriptor.kt`, `BlinkgirlDownloads.kt`, `BlinkgirlImageLoader.kt` |
| `data/local` (3) | `BlinkgirlDatabase.kt`, `BlinkgirlHistoryDao.kt`, `BlinkgirlHistoryEntity.kt` |
| `data/model` (1) | `BlinkgirlModels.kt` |
| `data/parser` (1) | `BlinkgirlParser.kt` |
| `data/remote` (3) | `BlinkgirlNetwork.kt`, `BlinkgirlRepo.kt`, `BlinkgirlService.kt` |
| `data/repository` (2) | `BlinkgirlHistoryRepo.kt`, `BlinkgirlHistoryStore.kt` |
| `di` (1) | `BlinkgirlModule.kt` |
| `ui/album` (4) | `BlinkgirlAlbumScreen.kt`, `BlinkgirlAlbumViewModel.kt`, `BlinkgirlPhotoLightbox.kt`, `BlinkgirlPhotosScreen.kt` |
| `ui/browse` (2) | `BlinkgirlBrowseScreen.kt`, `BlinkgirlBrowseViewModel.kt` |
| `ui/history` (2) | `BlinkgirlHistoryScreen.kt`, `BlinkgirlHistoryViewModel.kt` |
| `ui/home` (4) | `BlinkgirlAlbumGrid.kt`, `BlinkgirlHomeScreen.kt`, `BlinkgirlListViewModel.kt`, `BlinkgirlTagScreen.kt` |
| `ui/navigation` (1) | `BlinkgirlNavHost.kt` |
| `ui/search` (1) | `BlinkgirlSearchScreen.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `BlinkgirlAlbumRoute`, `BlinkgirlBrowseRoute`, `BlinkgirlHistoryRoute`, `BlinkgirlHomeRoute`, `BlinkgirlPhotosRoute`, `BlinkgirlSearchRoute`, `BlinkgirlSettingsHubRoute`, `BlinkgirlTagRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoCode`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=yes, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: yes
- `SiteVideoGridLayout`: no
- `SiteVideoMetaRow`: no
- `SiteVideoInfoBox`: no
- `SiteVideoTags`: no
- `SiteVideoActionBar`: yes
- `SiteHistoryScreen`: yes
- `SiteHubConfig`: yes
- `LoginLockedScreen`: no
- `LoginLockedContent`: no
- `CloudflareManager`: no
- `SitePagedListViewModel`: no
- `SiteVideoPlayer`: no
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/BlinkgirlParser.kt`

Parser functions (first 18): `cleanTitle`, `photoCountOf`, `countLabelOf`, `parseListPage`, `parseCards`, `nextPageUrl`, `parseCard`, `coverOf`, `resolve`, `parseAlbum`, `parsePhotos`, `parseCategories`, `hostOf`

Remote/repository files: `data/remote/BlinkgirlNetwork.kt`, `data/remote/BlinkgirlRepo.kt`, `data/remote/BlinkgirlService.kt`, `data/repository/BlinkgirlHistoryRepo.kt`, `data/repository/BlinkgirlHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- 11 base string key(s) missing from `values-ja` for `strings_site_blinkgirl.xml` (Android falls back to default `values`).
- 11 base string key(s) missing from `values-zh-rCN` for `strings_site_blinkgirl.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/Blinkgirl` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
