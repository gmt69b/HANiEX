# Cosplaytele — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Cosplaytele`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Cosplaytele/common/CosplayteleDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Cosplaytele` · `SiteType.COSPLAYTELE` |
| Category / kind | `COSPLAY` · Cosplay media |
| Default URLs | `"https://cosplaytele.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"Cosplaytele"` / `"cosplaytele"` (immutable) |
| Layout/player settings | gridColumnsSetting=false, cardDetailSetting=false, imageSetting=true, imageCardSetting=true, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 33 |
| Strings | `strings_site_cosplaytele.xml` — base 41, en 41, ja 1, zh-rCN 1 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `CosplayteleConstants.kt`, `CosplayteleDescriptor.kt`, `CosplayteleImageLoader.kt`, `CosplayteleSettings.kt` |
| `data/local` (3) | `CosplayteleDatabase.kt`, `CosplayteleHistoryDao.kt`, `CosplayteleHistoryEntity.kt` |
| `data/model` (1) | `CosplayteleModels.kt` |
| `data/parser` (1) | `CosplayteleParser.kt` |
| `data/remote` (5) | `CosplayteleNetwork.kt`, `CosplayteleRepo.kt`, `CosplayteleService.kt`, `CosplayteleStreamResolver.kt`, `CosplayteleWebSniffer.kt` |
| `data/repository` (2) | `CosplayteleHistoryRepo.kt`, `CosplayteleHistoryStore.kt` |
| `di` (1) | `CosplayteleModule.kt` |
| `ui/browse` (1) | `CosplayteleBrowseScreen.kt` |
| `ui/history` (2) | `CosplayteleHistoryScreen.kt`, `CosplayteleHistoryViewModel.kt` |
| `ui/home` (1) | `CosplayteleHomeScreen.kt` |
| `ui/list` (3) | `CosplayteleCardGrid.kt`, `CosplayteleListScreen.kt`, `CosplayteleListViewModel.kt` |
| `ui/navigation` (2) | `CosplayteleHubConfig.kt`, `CosplayteleNavHost.kt` |
| `ui/post` (5) | `CosplaytelePhotoViewer.kt`, `CosplayteleVideoPlayer.kt`, `CosplaytellePhotosScreen.kt`, `CosplaytellePostScreen.kt`, `CosplaytellePostViewModel.kt` |
| `ui/search` (1) | `CosplayteleSearchScreen.kt` |
| `ui/settings` (1) | `CosplayteleSettingsScreen.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `CosplayteleHistoryRoute`, `CosplayteleHomeRoute`, `CosplayteleListRoute`, `CosplaytelePhotosRoute`, `CosplaytelePostRoute`, `CosplayteleSearchRoute`, `CosplayteleSettingsHubRoute`, `CosplayteleSettingsRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `slug`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=yes, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: yes
- `SiteVideoGridLayout`: no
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

URL literals in constants: `https://cossora.stream`, `https://cossora.stream/`

Parser files: `data/parser/CosplayteleParser.kt`

Parser functions (first 18): `isSiteHost`, `postSlug`, `termOf`, `clean`, `usableTitle`, `firstSrcsetUrl`, `imgUrl`, `backgroundUrl`, `extensionOf`, `isImageUrl`, `buildCard`, `contentRoot`, `cardContainer`, `pickTitle`, `pickCover`, `parseCards`, `termKey`, `info`

Remote/repository files: `data/remote/CosplayteleNetwork.kt`, `data/remote/CosplayteleRepo.kt`, `data/remote/CosplayteleService.kt`, `data/remote/CosplayteleStreamResolver.kt`, `data/remote/CosplayteleWebSniffer.kt`, `data/repository/CosplayteleHistoryRepo.kt`, `data/repository/CosplayteleHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- 40 base string key(s) missing from `values-ja` for `strings_site_cosplaytele.xml` (Android falls back to default `values`).
- 40 base string key(s) missing from `values-zh-rCN` for `strings_site_cosplaytele.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/Cosplaytele` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
