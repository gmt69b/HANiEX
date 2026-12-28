# Strawberry — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Strawberry`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Strawberry/common/StrawberryDescriptor.kt`  
**Account surface:** cookie login + auth probe/account

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Strawberry` · `SiteType.STRAWBERRY` |
| Category / kind | `ONION` · Tor / .onion community |
| Default URLs | `—` |
| Cloudflare fronted flag / cloudflare package | `false` / no |
| Supports subscriptions tab | `false` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"Strawberry"` / `"strawberry"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 83 |
| Strings | `strings_site_strawberry.xml` — base 236, en 236, ja 85, zh-rCN 85 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `(root)` (1) | `StrawberrySiteType.kt` |
| `common` (7) | `StrawberryConstants.kt`, `StrawberryDescriptor.kt`, `StrawberryEndpointCodec.kt`, `StrawberryQuality.kt`, `StrawberrySitePreferences.kt`, `StrawberryThumbCache.kt`, `StrawberryUrlUtils.kt` |
| `data/local` (6) | `StrawberryDatabase.kt`, `StrawberryHistoryDao.kt`, `StrawberryHistoryEntity.kt`, `StrawberryHistoryRepo.kt`, `StrawberryProfileCache.kt`, `StrawberrySearchHistoryRepo.kt` |
| `data/model` (3) | `StrawberryMirrorStatus.kt`, `StrawberryModels.kt`, `StrawberryOptions.kt` |
| `data/parser` (6) | `StrawberryChatParser.kt`, `StrawberryHtmlUtils.kt`, `StrawberryListingParser.kt`, `StrawberryPageParser.kt`, `StrawberryWatchParser.kt`, `TorWatchStatusParser.kt` |
| `data/remote` (14) | `StrawberryAuthProbe.kt`, `StrawberryAuthRepo.kt`, `StrawberryChatRepo.kt`, `StrawberryCookieJar.kt`, `StrawberryCookieManager.kt`, `StrawberryCredentialsStore.kt`, `StrawberryDailyViewLimit.kt`, `StrawberryMirrorStatusRepo.kt` … (+6) |
| `di` (1) | `StrawberryModule.kt` |
| `github` (4) | `GithubApi.kt`, `GithubDownloaderRepo.kt`, `GithubDownloaderStore.kt`, `StrawberryDownloadedIds.kt` |
| `ui/account` (3) | `StrawberryCreatorStatusScreen.kt`, `StrawberryPasswordScreen.kt`, `StrawberrySiteSettingsScreen.kt` |
| `ui/announcement` (1) | `StrawberryAnnouncementsScreen.kt` |
| `ui/auth` (3) | `StrawberryCaptchaImage.kt`, `StrawberryLoginScreen.kt`, `StrawberryRegisterScreen.kt` |
| `ui/categories` (1) | `StrawberryCategoriesScreen.kt` |
| `ui/chat` (2) | `StrawberryChatScreen.kt`, `StrawberryChatViewModel.kt` |
| `ui/components` (3) | `StrawberryDownloadTags.kt`, `StrawberryVideoCard.kt`, `StrawberryWatched.kt` |
| `ui/gate` (2) | `StrawberryGateScreen.kt`, `StrawberryGateState.kt` |
| `ui/github` (1) | `GithubDownloaderScreen.kt` |
| `ui/history` (2) | `StrawberryHistoryScreen.kt`, `StrawberryHistoryViewModel.kt` |
| `ui/home` (4) | `StrawberryHomeScreen.kt`, `StrawberryHomeViewModel.kt`, `StrawberryPageJump.kt`, `StrawberryPageProgressBar.kt` |
| `ui/listing` (1) | `StrawberryListingScreen.kt` |
| `ui/navigation` (3) | `StrawberryHubConfig.kt`, `StrawberryNavHost.kt`, `StrawberryRoutes.kt` |
| `ui/page` (1) | `StrawberryInfoPageScreen.kt` |
| `ui/picture` (1) | `StrawberryPicturesScreen.kt` |
| `ui/search` (2) | `StrawberrySearchScreen.kt`, `StrawberrySearchViewModel.kt` |
| `ui/settings` (4) | `StrawberryCookieSettingsScreen.kt`, `StrawberryMirrorStatusCrad.kt`, `StrawberryMirrorStatusViewModel.kt`, `StrawberrySettingsScreen.kt` |
| `ui/tag` (2) | `StrawberryTagScreen.kt`, `StrawberryTagsIndexScreen.kt` |
| `ui/user` (1) | `StrawberryUserScreen.kt` |
| `ui/video` (4) | `StrawberrySubtitleHelper.kt`, `StrawberryVideoPlayer.kt`, `StrawberryVideoScreen.kt`, `StrawberryVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `StrawberryAccountSettingsRoute`, `StrawberryAnnouncementsRoute`, `StrawberryCategoriesRoute`, `StrawberryChatRoute`, `StrawberryCookieRoute`, `StrawberryCreatorStatusRoute`, `StrawberryGateRoute`, `StrawberryGithubDownloaderRoute`, `StrawberryHistoryRoute`, `StrawberryHomeRoute`, `StrawberryListingRoute`, `StrawberryLoginRoute`, `StrawberryPageRoute`, `StrawberryPasswordRoute`, `StrawberryPicturesRoute`, `StrawberryRegisterRoute`, `StrawberrySearchRoute`, `StrawberrySettingsRoute`, `StrawberrySiteSettingsRoute`, `StrawberryTagRoute`, `StrawberryTagsIndexRoute`, `StrawberryUserRoute`, `StrawberryVideoRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoId`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=no, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: yes
- `SiteVideoGridLayout`: no
- `SiteVideoMetaRow`: yes
- `SiteVideoInfoBox`: yes
- `SiteVideoTags`: yes
- `SiteVideoActionBar`: yes
- `SiteHistoryScreen`: no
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

Parser files: `data/parser/StrawberryChatParser.kt`, `data/parser/StrawberryHtmlUtils.kt`, `data/parser/StrawberryListingParser.kt`, `data/parser/StrawberryPageParser.kt`, `data/parser/StrawberryWatchParser.kt`, `data/parser/TorWatchStatusParser.kt`

Parser functions (first 18): `parseChatPage`, `parseMessages`, `textWithBreaks`, `detectLoginRequired`, `detectRateLimited`, `parseViews`, `parseViewsCount`, `parseDurationSeconds`, `parseTrailingNumber`, `parseTrailingLong`, `extractVideoId`, `extractPathSegment`, `cleanText`, `parseHomePage`, `parseCurrentUsername`, `parseCurrentUserDisplayName`, `fileAnchors`, `isLockedCard`

Remote/repository files: `data/remote/StrawberryAuthProbe.kt`, `data/remote/StrawberryAuthRepo.kt`, `data/remote/StrawberryChatRepo.kt`, `data/remote/StrawberryCookieJar.kt`, `data/remote/StrawberryCookieManager.kt`, `data/remote/StrawberryCredentialsStore.kt`, `data/remote/StrawberryDailyViewLimit.kt`, `data/remote/StrawberryMirrorStatusRepo.kt`, `data/remote/StrawberryNetwork.kt`, `data/remote/StrawberryNetworkRepo.kt`, `data/remote/StrawberryRateLimitInterceptor.kt`, `data/remote/StrawberryService.kt`, `data/remote/StrawberryStreamFetcher.kt`, `data/remote/StrawberryTorChecker.kt`

Auth/account files: `data/remote/StrawberryAuthProbe.kt`, `data/remote/StrawberryAuthRepo.kt`, `ui/auth/StrawberryLoginScreen.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- 151 base string key(s) missing from `values-ja` for `strings_site_strawberry.xml` (Android falls back to default `values`).
- 151 base string key(s) missing from `values-zh-rCN` for `strings_site_strawberry.xml` (Android falls back to default `values`).
- No `deepLink` lambda in descriptor; confirm whether deep links are handled elsewhere or unsupported.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/Strawberry` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
