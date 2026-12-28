# OnAir — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.OnAir`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/OnAir/common/OnAirDescriptor.kt`  
**Account surface:** cookie login + auth probe/account

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `OnAir` · `SiteType.ONAIR` |
| Category / kind | `ONION` · Tor / .onion community |
| Default URLs | `—` |
| Cloudflare fronted flag / cloudflare package | `false` / no |
| Supports subscriptions tab | `false` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"OnAir"` / `"onair"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 72 |
| Strings | `strings_sites_common.xml` — base 269, en 269, ja 105, zh-rCN 105 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `(root)` (1) | `OnAirSiteType.kt` |
| `common` (7) | `OnAirConstants.kt`, `OnAirDescriptor.kt`, `OnAirEndpointCodec.kt`, `OnAirQuality.kt`, `OnAirSitePreferences.kt`, `OnAirThumbCache.kt`, `OnAirUrlUtils.kt` |
| `data/local` (6) | `OnAirDatabase.kt`, `OnAirHistoryDao.kt`, `OnAirHistoryEntity.kt`, `OnAirHistoryRepo.kt`, `OnAirProfileCache.kt`, `OnAirSearchHistoryRepo.kt` |
| `data/model` (3) | `OnAirMirrorStatus.kt`, `OnAirModels.kt`, `OnAirOptions.kt` |
| `data/parser` (5) | `OnAirChatParser.kt`, `OnAirHtmlUtils.kt`, `OnAirListingParser.kt`, `OnAirWatchParser.kt`, `TorWatchStatusParser.kt` |
| `data/remote` (11) | `OnAirAuthProbe.kt`, `OnAirAuthRepo.kt`, `OnAirChatRepo.kt`, `OnAirCookieJar.kt`, `OnAirCookieManager.kt`, `OnAirMirrorStatusRepo.kt`, `OnAirNetwork.kt`, `OnAirNetworkRepo.kt` … (+3) |
| `di` (1) | `OnAirModule.kt` |
| `github` (4) | `GithubApi.kt`, `GithubDownloaderRepo.kt`, `GithubDownloaderStore.kt`, `OnAirDownloadedIds.kt` |
| `ui/announcement` (1) | `OnAirAnnouncementsScreen.kt` |
| `ui/auth` (2) | `OnAirLoginScreen.kt`, `OnAirRegisterScreen.kt` |
| `ui/chat` (2) | `OnAirChatScreen.kt`, `OnAirChatViewModel.kt` |
| `ui/components` (3) | `OnAirDownloadTags.kt`, `OnAirVideoCard.kt`, `OnAirWatched.kt` |
| `ui/gate` (2) | `OnAirGateScreen.kt`, `OnAirGateState.kt` |
| `ui/github` (1) | `GithubDownloaderScreen.kt` |
| `ui/history` (2) | `OnAirHistoryScreen.kt`, `OnAirHistoryViewModel.kt` |
| `ui/home` (4) | `OnAirHomeScreen.kt`, `OnAirHomeViewModel.kt`, `OnAirPageJump.kt`, `OnAirPageProgressBar.kt` |
| `ui/navigation` (3) | `OnAirHubConfig.kt`, `OnAirNavHost.kt`, `OnAirRoutes.kt` |
| `ui/picture` (1) | `OnAirPicturesScreen.kt` |
| `ui/search` (2) | `OnAirSearchScreen.kt`, `OnAirSearchViewModel.kt` |
| `ui/settings` (4) | `OnAirCookieSettingsScreen.kt`, `OnAirMirrorStatusCrad.kt`, `OnAirMirrorStatusViewModel.kt`, `OnAirSettingsScreen.kt` |
| `ui/tag` (2) | `OnAirTagScreen.kt`, `OnAirTagsIndexScreen.kt` |
| `ui/user` (1) | `OnAirUserScreen.kt` |
| `ui/video` (4) | `OnAirSubtitleHelper.kt`, `OnAirVideoPlayer.kt`, `OnAirVideoScreen.kt`, `OnAirVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `OnAirAccountSettingsRoute`, `OnAirAnnouncementsRoute`, `OnAirChatRoute`, `OnAirCookieRoute`, `OnAirGateRoute`, `OnAirGithubDownloaderRoute`, `OnAirHistoryRoute`, `OnAirHomeRoute`, `OnAirLoginRoute`, `OnAirPicturesRoute`, `OnAirRegisterRoute`, `OnAirSearchRoute`, `OnAirSettingsRoute`, `OnAirTagRoute`, `OnAirTagsIndexRoute`, `OnAirUserRoute`, `OnAirVideoRoute`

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

Parser files: `data/parser/OnAirChatParser.kt`, `data/parser/OnAirHtmlUtils.kt`, `data/parser/OnAirListingParser.kt`, `data/parser/OnAirWatchParser.kt`, `data/parser/TorWatchStatusParser.kt`

Parser functions (first 18): `parseChatPage`, `parseMessages`, `detectLoginRequired`, `detectRateLimited`, `parseViews`, `parseViewsCount`, `parseDurationSeconds`, `parseTrailingNumber`, `parseTrailingLong`, `extractVideoId`, `extractPathSegment`, `cleanText`, `parseHomePage`, `parseCurrentUsername`, `parseUserBio`, `parseUserAvatar`, `parseUserFollowerCount`, `parseUserFollowingCount`

Remote/repository files: `data/remote/OnAirAuthProbe.kt`, `data/remote/OnAirAuthRepo.kt`, `data/remote/OnAirChatRepo.kt`, `data/remote/OnAirCookieJar.kt`, `data/remote/OnAirCookieManager.kt`, `data/remote/OnAirMirrorStatusRepo.kt`, `data/remote/OnAirNetwork.kt`, `data/remote/OnAirNetworkRepo.kt`, `data/remote/OnAirService.kt`, `data/remote/OnAirStreamFetcher.kt`, `data/remote/OnAirTorChecker.kt`

Auth/account files: `data/remote/OnAirAuthProbe.kt`, `data/remote/OnAirAuthRepo.kt`, `ui/auth/OnAirLoginScreen.kt`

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

- Static inventory generated from `app/src/main/java/.../SitesHub/OnAir` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
