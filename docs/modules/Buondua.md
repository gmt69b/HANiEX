# Buondua — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Buondua`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Buondua/common/BuonduaDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Buondua` · `SiteType.BUONDUA` |
| Category / kind | `GALLERY_COSPLAY` · Gallery / photo album |
| Default URLs | `"https://buondua.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `false` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"Buondua"` / `"buondua"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=false, imageSetting=true, imageCardSetting=true, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 29 |
| Strings | `strings_site_buondua.xml` — base 17, en 17, ja 0, zh-rCN 0 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `BuonduaConstants.kt`, `BuonduaDescriptor.kt`, `BuonduaDownloads.kt`, `BuonduaImageLoader.kt` |
| `data/local` (3) | `BuonduaDatabase.kt`, `BuonduaHistoryDao.kt`, `BuonduaHistoryEntity.kt` |
| `data/model` (1) | `BuonduaModels.kt` |
| `data/parser` (1) | `BuonduaParser.kt` |
| `data/remote` (3) | `BuonduaNetwork.kt`, `BuonduaRepo.kt`, `BuonduaService.kt` |
| `data/repository` (2) | `BuonduaHistoryRepo.kt`, `BuonduaHistoryStore.kt` |
| `di` (1) | `BuonduaModule.kt` |
| `ui/album` (6) | `BuonduaAlbumScreen.kt`, `BuonduaAlbumViewModel.kt`, `BuonduaPhotoLightbox.kt`, `BuonduaPhotosScreen.kt`, `BuonduaVideoPlayer.kt`, `BuonduaVideoSection.kt` |
| `ui/history` (2) | `BuonduaHistoryScreen.kt`, `BuonduaHistoryViewModel.kt` |
| `ui/home` (4) | `BuonduaAlbumGrid.kt`, `BuonduaHomeScreen.kt`, `BuonduaListViewModel.kt`, `BuonduaTagScreen.kt` |
| `ui/navigation` (1) | `BuonduaNavHost.kt` |
| `ui/search` (1) | `BuonduaSearchScreen.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `BuonduaAlbumRoute`, `BuonduaHistoryRoute`, `BuonduaHomeRoute`, `BuonduaPhotosRoute`, `BuonduaSearchRoute`, `BuonduaSettingsHubRoute`, `BuonduaTagRoute`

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
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/BuonduaParser.kt`

Parser functions (first 18): `cleanTitle`, `parseListPage`, `nextPageUrl`, `parseCard`, `countLabelOf`, `parseAlbum`, `imageUrlOf`, `backgroundUrlOf`, `coverOf`, `albumCodesIn`, `cardContainerOf`, `collectRelated`, `hostOf`, `parsePhotos`, `collect`, `fileNameOf`, `parseVideos`, `add`

Remote/repository files: `data/remote/BuonduaNetwork.kt`, `data/remote/BuonduaRepo.kt`, `data/remote/BuonduaService.kt`, `data/repository/BuonduaHistoryRepo.kt`, `data/repository/BuonduaHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- 17 base string key(s) missing from `values-ja` for `strings_site_buondua.xml` (Android falls back to default `values`).
- 17 base string key(s) missing from `values-zh-rCN` for `strings_site_buondua.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/Buondua` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
