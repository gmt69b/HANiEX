# LeakGallery — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.LeakGallery`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/LeakGallery/common/LeakGalleryDescriptor.kt`  
**Account surface:** session + login/account screen

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `LeakGallery` · `SiteType.LEAKGALLERY` |
| Category / kind | `CREATOR` · Creator feed / posts |
| Default URLs | `"https://leakgallery.com"` |
| Cloudflare fronted flag / cloudflare package | `false` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"LeakGallery"` / `"leakgallery"` (immutable) |
| Layout/player settings | gridColumnsSetting=false, cardDetailSetting=false, imageSetting=true, imageCardSetting=true, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 41 |
| Strings | `strings_site_leakgallery.xml` — base 98, en 98, ja 98, zh-rCN 98 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (5) | `LeakGalleryConstants.kt`, `LeakGalleryDescriptor.kt`, `LeakGalleryImageLoader.kt`, `LeakGallerySession.kt`, `LeakGallerySettings.kt` |
| `data/local` (3) | `LeakGalleryDatabase.kt`, `LeakGalleryHistoryDao.kt`, `LeakGalleryHistoryEntity.kt` |
| `data/model` (2) | `LeakGalleryAccountModels.kt`, `LeakGalleryModels.kt` |
| `data/parser` (1) | `LeakGalleryParser.kt` |
| `data/remote` (4) | `LeakGalleryAuth.kt`, `LeakGalleryCookieJar.kt`, `LeakGalleryNetwork.kt`, `LeakGalleryRepo.kt` |
| `data/repository` (2) | `LeakGalleryHistoryRepo.kt`, `LeakGalleryHistoryStore.kt` |
| `di` (1) | `LeakGalleryModule.kt` |
| `ui/account` (5) | `LeakGalleryAccountScreen.kt`, `LeakGalleryCaptcha.kt`, `LeakGalleryCollectionScreen.kt`, `LeakGalleryLoginScreen.kt`, `LeakGalleryNotificationsScreen.kt` |
| `ui/history` (2) | `LeakGalleryHistoryScreen.kt`, `LeakGalleryHistoryViewModel.kt` |
| `ui/home` (1) | `LeakGalleryHomeScreen.kt` |
| `ui/list` (4) | `LeakGalleryCardGrid.kt`, `LeakGalleryListScreen.kt`, `LeakGalleryListViewModel.kt`, `LeakGalleryProfileHeader.kt` |
| `ui/navigation` (2) | `LeakGalleryHubConfig.kt`, `LeakGalleryNavHost.kt` |
| `ui/post` (6) | `LeakGalleryPhotoViewer.kt`, `LeakGalleryPhotosScreen.kt`, `LeakGalleryPostScreen.kt`, `LeakGalleryPostSocial.kt`, `LeakGalleryPostViewModel.kt`, `LeakGalleryVideoPlayer.kt` |
| `ui/search` (1) | `LeakGallerySearchScreen.kt` |
| `ui/settings` (1) | `LeakGallerySettingsScreen.kt` |
| `ui/shorts` (1) | `LeakGalleryShortsScreen.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `LeakGalleryAccountRoute`, `LeakGalleryFollowingRoute`, `LeakGalleryHistoryRoute`, `LeakGalleryHomeRoute`, `LeakGalleryLikedRoute`, `LeakGalleryListRoute`, `LeakGalleryLoginRoute`, `LeakGalleryNotificationsRoute`, `LeakGalleryPhotosRoute`, `LeakGalleryPostRoute`, `LeakGallerySearchRoute`, `LeakGallerySettingsHubRoute`, `LeakGallerySettingsRoute`, `LeakGalleryShortsRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `slug`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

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
- `LoginLockedScreen`: yes
- `LoginLockedContent`: yes
- `CloudflareManager`: no
- `SitePagedListViewModel`: no
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: yes
- `SiteShortsPlayer`: yes

## 4. Networking, parsing & account

URL literals in constants: `https://api.leakgallery.com`, `https://cdn.leakgallery.com`

Parser files: `data/parser/LeakGalleryParser.kt`

Parser functions (first 18): `appToken`, `isVideoPath`, `profileOf`, `parseRoot`, `mediaOf`, `walk`, `parseList`, `parseDetail`, `parseToken`, `requires2fa`, `errorCode`, `errorMessage`, `errorMethod`, `parseMe`, `parsePremium`, `parseCount`, `parseStatistics`, `parseLikes`

Remote/repository files: `data/remote/LeakGalleryAuth.kt`, `data/remote/LeakGalleryCookieJar.kt`, `data/remote/LeakGalleryNetwork.kt`, `data/remote/LeakGalleryRepo.kt`, `data/repository/LeakGalleryHistoryRepo.kt`, `data/repository/LeakGalleryHistoryStore.kt`

Auth/account files: `common/LeakGallerySession.kt`, `data/model/LeakGalleryAccountModels.kt`, `data/remote/LeakGalleryAuth.kt`, `ui/account/LeakGalleryAccountScreen.kt`, `ui/account/LeakGalleryLoginScreen.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- No `deepLink` lambda in descriptor; confirm whether deep links are handled elsewhere or unsupported.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/LeakGallery` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
