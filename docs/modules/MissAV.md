# MissAV — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.MissAV`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/MissAV/common/MissAvDescriptor.kt`  
**Account surface:** account repo/screen (MissAvAuth)

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `MissAV` · `SiteType.MISSAV` |
| Category / kind | `JAV` · JAV video |
| Default URLs | `"https://missav.ws/", "https://missav.live/", "https://missav.ai/"` |
| Cloudflare fronted flag / cloudflare package | `true` / yes |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"MissAV"` / `"missav"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=false, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 46 |
| Strings | `strings_sites_common.xml` — base 269, en 269, ja 105, zh-rCN 105 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `cloudflare` (2) | `MissAvCloudflareInterceptor.kt`, `MissAvCloudflareSolver.kt` |
| `common` (3) | `MissAvConstants.kt`, `MissAvDescriptor.kt`, `MissAvTags.kt` |
| `data/local` (3) | `MissAvDatabase.kt`, `MissAvHistoryDao.kt`, `MissAvHistoryEntity.kt` |
| `data/model` (2) | `MissAvAccountModels.kt`, `MissAvModels.kt` |
| `data/parser` (2) | `MissAvAccountParser.kt`, `MissAvParser.kt` |
| `data/remote` (7) | `MissAvAccountRepo.kt`, `MissAvAuth.kt`, `MissAvCookieJar.kt`, `MissAvNetwork.kt`, `MissAvNetworkRepo.kt`, `MissAvService.kt`, `MissAvVideoUrls.kt` |
| `data/repository` (1) | `MissAvHistoryRepo.kt` |
| `di` (1) | `MissAVModule.kt` |
| `ui/account` (2) | `MissAvAccountScreens.kt`, `MissAvVideoAccountActions.kt` |
| `ui/components` (2) | `MissAvGenreSheet.kt`, `MissAvSortFilterSheet.kt` |
| `ui/history` (2) | `MissAvHistoryScreen.kt`, `MissAvHistoryViewModel.kt` |
| `ui/home` (8) | `MissAvHomeCategory.kt`, `MissAvHomeScreen.kt`, `MissAvHomeSettingsScreen.kt`, `MissAvHomeViewModel.kt`, `MissAvHostSettingsScreen.kt`, `MissAvQualitySettingsScreen.kt`, `MissAvSettingsHub.kt`, `MissAvSubtitleSettingsScreen.kt` |
| `ui/navigation` (2) | `MissAvHubConfig.kt`, `MissAvNavHost.kt` |
| `ui/search` (2) | `MissAvSearchHistoryRepo.kt`, `MissAvSearchScreen.kt` |
| `ui/video` (5) | `MissAvRelatedVideos.kt`, `MissAvSubtitle.kt`, `MissAvVideoControls.kt`, `MissAvVideoDetails.kt`, `MissAvVideoScreen.kt` |
| `viewmodel` (2) | `MissAvAccountViewModel.kt`, `MissAvViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `MissAvAccountRoute`, `MissAvActressRoute`, `MissAvActressesRoute`, `MissAvCreatePlaylistRoute`, `MissAvHistoryRoute`, `MissAvHomeCategoriesRoute`, `MissAvHomeRoute`, `MissAvHostSettingsRoute`, `MissAvLoginRoute`, `MissAvPlaylistRoute`, `MissAvPlaylistsRoute`, `MissAvQualitySettingsRoute`, `MissAvSavedRoute`, `MissAvSearchRoute`, `MissAvSettingsHubRoute`, `MissAvSiteHistoryRoute`, `MissAvSubtitleSettingsRoute`, `MissAvVideoRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoRouteFull`, `searchRoute`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=no, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: no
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
- `SiteVideoPlayer`: no
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

URL literals in constants: `https://missav.ws/`, `https://missav.live/`, `https://missav.ai/`, `https://client-rapi-missav.recombee.com`

Parser files: `data/parser/MissAvAccountParser.kt`, `data/parser/MissAvParser.kt`

Parser functions (first 18): `extractItemKey`, `extractActressLinks`, `extractMagnet`, `extractActressId`, `parseActressProfile`, `parseTweets`, `parseVideoList`, `parseActresses`, `parsePlaylists`, `parsePlaylistTitle`, `hasNext`, `parseLogin`, `parseErrorMessage`, `parseViewStateOrNull`, `parseViewState`, `parsePlaylistOptions`, `parseCreatePlaylistForm`, `parse`

Remote/repository files: `data/remote/MissAvAccountRepo.kt`, `data/remote/MissAvAuth.kt`, `data/remote/MissAvCookieJar.kt`, `data/remote/MissAvNetwork.kt`, `data/remote/MissAvNetworkRepo.kt`, `data/remote/MissAvService.kt`, `data/remote/MissAvVideoUrls.kt`, `data/repository/MissAvHistoryRepo.kt`

Auth/account files: `data/model/MissAvAccountModels.kt`, `data/parser/MissAvAccountParser.kt`, `data/remote/MissAvAccountRepo.kt`, `data/remote/MissAvAuth.kt`, `ui/account/MissAvAccountScreens.kt`, `ui/account/MissAvVideoAccountActions.kt`, `viewmodel/MissAvAccountViewModel.kt`

Cloudflare package files: `cloudflare/MissAvCloudflareInterceptor.kt`, `cloudflare/MissAvCloudflareSolver.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- 164 base string key(s) missing from `values-ja` for `strings_sites_common.xml` (Android falls back to default `values`).
- 164 base string key(s) missing from `values-zh-rCN` for `strings_sites_common.xml` (Android falls back to default `values`).
- No `deepLink` lambda in descriptor; confirm whether deep links are handled elsewhere or unsupported.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/MissAV` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
