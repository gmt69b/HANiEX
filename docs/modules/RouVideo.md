# RouVideo — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.RouVideo`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/RouVideo/common/RouVideoDescriptor.kt`  
**Account surface:** web login + auth + account screen

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `applicationContext.getString(R.string.site_rouvideo_name)` · `SiteType.ROUVIDEO` |
| Category / kind | `AMATEUR_CAM` · Amateur / cam video |
| Default URLs | `"https://rou.video"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"RouVideo"` / `"rouvideo"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 45 |
| Strings | `strings_site_rouvideo.xml` — base 161, en 161, ja 1, zh-rCN 1 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (6) | `RouVideoConstants.kt`, `RouVideoDescriptor.kt`, `RouVideoFormat.kt`, `RouVideoImageLoader.kt`, `RouVideoSettings.kt`, `RouVideoTagLabels.kt` |
| `data/local` (3) | `RouVideoDatabase.kt`, `RouVideoHistoryDao.kt`, `RouVideoHistoryEntity.kt` |
| `data/model` (2) | `RouVideoAccountModels.kt`, `RouVideoModels.kt` |
| `data/parser` (3) | `RouVideoAccountParser.kt`, `RouVideoLiteral.kt`, `RouVideoParser.kt` |
| `data/remote` (7) | `RouVideoAccountRepo.kt`, `RouVideoAuth.kt`, `RouVideoCookieJar.kt`, `RouVideoNetwork.kt`, `RouVideoPngWrap.kt`, `RouVideoRepo.kt`, `RouVideoService.kt` |
| `data/repository` (2) | `RouVideoHistoryRepo.kt`, `RouVideoHistoryStore.kt` |
| `di` (1) | `RouVideoModule.kt` |
| `ui/account` (3) | `RouVideoAccountComponents.kt`, `RouVideoAccountScreen.kt`, `RouVideoProfileEditScreen.kt` |
| `ui/categories` (1) | `RouVideoCategoriesScreen.kt` |
| `ui/history` (2) | `RouVideoHistoryScreen.kt`, `RouVideoHistoryViewModel.kt` |
| `ui/home` (4) | `RouVideoHomeScreen.kt`, `RouVideoListViewModel.kt`, `RouVideoTagScreen.kt`, `RouVideoVideoGrid.kt` |
| `ui/library` (2) | `RouVideoFollowsViewModel.kt`, `RouVideoLibraryScreen.kt` |
| `ui/login` (1) | `RouVideoWebLogin.kt` |
| `ui/navigation` (2) | `RouVideoHubConfig.kt`, `RouVideoNavHost.kt` |
| `ui/search` (1) | `RouVideoSearchScreen.kt` |
| `ui/settings` (2) | `RouVideoHostSettingsScreen.kt`, `RouVideoSettingsScreen.kt` |
| `ui/video` (3) | `RouVideoVideoPlayer.kt`, `RouVideoVideoScreen.kt`, `RouVideoVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `RouVideoAccountRoute`, `RouVideoCategoriesRoute`, `RouVideoHistoryRoute`, `RouVideoHomeRoute`, `RouVideoHostSettingsRoute`, `RouVideoLibraryRoute`, `RouVideoProfileEditRoute`, `RouVideoSearchRoute`, `RouVideoSettingsHubRoute`, `RouVideoSettingsRoute`, `RouVideoTagRoute`, `RouVideoVideoRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoCode`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=no, drawer sections=yes.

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
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/RouVideoAccountParser.kt`, `data/parser/RouVideoLiteral.kt`, `data/parser/RouVideoParser.kt`

Parser functions (first 18): `parseSessionUser`, `parseUserIdFromLinks`, `parseFavorites`, `parseHistory`, `parseFollows`, `loaderObject`, `allLoaderObjects`, `decodeEv`, `streamPathFromEv`, `readValue`, `readObject`, `readArray`, `readKey`, `readString`, `readNumber`, `readRef`, `readWord`, `skipWs`

Remote/repository files: `data/remote/RouVideoAccountRepo.kt`, `data/remote/RouVideoAuth.kt`, `data/remote/RouVideoCookieJar.kt`, `data/remote/RouVideoNetwork.kt`, `data/remote/RouVideoPngWrap.kt`, `data/remote/RouVideoRepo.kt`, `data/remote/RouVideoService.kt`, `data/repository/RouVideoHistoryRepo.kt`, `data/repository/RouVideoHistoryStore.kt`

Auth/account files: `data/model/RouVideoAccountModels.kt`, `data/parser/RouVideoAccountParser.kt`, `data/remote/RouVideoAccountRepo.kt`, `data/remote/RouVideoAuth.kt`, `ui/account/RouVideoAccountComponents.kt`, `ui/account/RouVideoAccountScreen.kt`, `ui/login/RouVideoWebLogin.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- 160 base string key(s) missing from `values-ja` for `strings_site_rouvideo.xml` (Android falls back to default `values`).
- 160 base string key(s) missing from `values-zh-rCN` for `strings_site_rouvideo.xml` (Android falls back to default `values`).
- No `deepLink` lambda in descriptor; confirm whether deep links are handled elsewhere or unsupported.
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/RouVideo` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
