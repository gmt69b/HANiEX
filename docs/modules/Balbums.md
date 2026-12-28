# Balbums — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Balbums`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Balbums/common/BalbumsDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Balbums` · `SiteType.BALBUMS` |
| Category / kind | `GALLERY_COSPLAY` · Gallery / photo album |
| Default URLs | `"https://balbums.st"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `false` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"Balbums"` / `"balbums"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=false, imageSetting=true, imageCardSetting=true, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 28 |
| Strings | `strings_site_balbums.xml` — base 16, en 16, ja 16, zh-rCN 16 |
| Tests | `test/java/com/yenaly/han1meviewer/SitesHub/Balbums/BalbumsKindTest.kt` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `BalbumsConstants.kt`, `BalbumsDescriptor.kt`, `BalbumsDownloads.kt`, `BalbumsImageLoader.kt` |
| `data/local` (3) | `BalbumsDatabase.kt`, `BalbumsHistoryDao.kt`, `BalbumsHistoryEntity.kt` |
| `data/model` (1) | `BalbumsModels.kt` |
| `data/parser` (1) | `BalbumsParser.kt` |
| `data/remote` (3) | `BalbumsNetwork.kt`, `BalbumsRepo.kt`, `BalbumsService.kt` |
| `data/repository` (2) | `BalbumsHistoryRepo.kt`, `BalbumsHistoryStore.kt` |
| `di` (1) | `BalbumsModule.kt` |
| `ui/album` (6) | `BalbumsAlbumScreen.kt`, `BalbumsAlbumViewModel.kt`, `BalbumsFileScreen.kt`, `BalbumsFileViewModel.kt`, `BalbumsPhotoLightbox.kt`, `BalbumsVideoPlayer.kt` |
| `ui/history` (2) | `BalbumsHistoryScreen.kt`, `BalbumsHistoryViewModel.kt` |
| `ui/home` (3) | `BalbumsHomeScreen.kt`, `BalbumsItemGrid.kt`, `BalbumsListViewModel.kt` |
| `ui/navigation` (1) | `BalbumsNavHost.kt` |
| `ui/search` (1) | `BalbumsSearchScreen.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `BalbumsAlbumRoute`, `BalbumsFileRoute`, `BalbumsHistoryRoute`, `BalbumsHomeRoute`, `BalbumsSearchRoute`, `BalbumsSettingsHubRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoCode`, `videoCode`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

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
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

URL literals in constants: `https://bunkr.cr`, `https://glb-apisign.cdn.cr/sign`

Parser files: `data/parser/BalbumsParser.kt`

Parser functions (first 18): `kindOfName`, `kindOfMime`, `unescapeJs`, `cleanUrl`, `parseListPage`, `parseCard`, `parseLive`, `viewersLabel`, `parseAlbum`, `parseAlbumRow`, `parseFilePage`

Remote/repository files: `data/remote/BalbumsNetwork.kt`, `data/remote/BalbumsRepo.kt`, `data/remote/BalbumsService.kt`, `data/repository/BalbumsHistoryRepo.kt`, `data/repository/BalbumsHistoryStore.kt`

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

- Static inventory generated from `app/src/main/java/.../SitesHub/Balbums` at branch `feature` (2026-12-28).
- Existing tests listed in Snapshot; CI workflow runs debug APK compile, not unit tests.
- No module code changes recorded in this documentation pass unless noted above.
