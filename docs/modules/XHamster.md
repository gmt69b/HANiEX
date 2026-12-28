# XHamster — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.XHamster`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/XHamster/common/XHamsterDescriptor.kt`  
**Account surface:** auth/session/account/settings

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `applicationContext.getString(R.string.site_xhamster_name)` · `SiteType.XHAMSTER` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://xhamster.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"xHamster"` / `"xhamster"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=true, shortsCardSetting=true, playerSettings=true |
| Kotlin files | 54 |
| Strings | `strings_site_xhamster.xml` — base 183, en 183, ja 0, zh-rCN 0 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (6) | `XHamsterConstants.kt`, `XHamsterDescriptor.kt`, `XHamsterFormat.kt`, `XHamsterImageLoader.kt`, `XHamsterSession.kt`, `XHamsterSettings.kt` |
| `data/local` (3) | `XHamsterDatabase.kt`, `XHamsterHistoryDao.kt`, `XHamsterHistoryEntity.kt` |
| `data/model` (1) | `XHamsterModels.kt` |
| `data/parser` (4) | `XHamsterEntityParser.kt`, `XHamsterListsParser.kt`, `XHamsterMomentsParser.kt`, `XHamsterParser.kt` |
| `data/remote` (10) | `XHamsterAccountRepo.kt`, `XHamsterAuth.kt`, `XHamsterCookieJar.kt`, `XHamsterMomentsRepo.kt`, `XHamsterNetwork.kt`, `XHamsterPrefsRepo.kt`, `XHamsterRepo.kt`, `XHamsterService.kt` … (+2) |
| `data/repository` (2) | `XHamsterHistoryRepo.kt`, `XHamsterHistoryStore.kt` |
| `di` (1) | `XHamsterModule.kt` |
| `ui/account` (1) | `XHamsterAccountScreen.kt` |
| `ui/categories` (1) | `XHamsterCategoriesScreen.kt` |
| `ui/discover` (1) | `XHamsterDiscover.kt` |
| `ui/entities` (3) | `XHamsterAccountEditor.kt`, `XHamsterEntityScreens.kt`, `XHamsterPagedViewModel.kt` |
| `ui/gallery` (1) | `XHamsterGalleryScreen.kt` |
| `ui/history` (2) | `XHamsterHistoryScreen.kt`, `XHamsterHistoryViewModel.kt` |
| `ui/home` (3) | `XHamsterHomeScreen.kt`, `XHamsterListViewModel.kt`, `XHamsterVideoGrid.kt` |
| `ui/library` (1) | `XHamsterLibraryScreen.kt` |
| `ui/navigation` (2) | `XHamsterHubConfig.kt`, `XHamsterNavHost.kt` |
| `ui/profile` (1) | `XHamsterProfileScreen.kt` |
| `ui/search` (1) | `XHamsterSearchScreen.kt` |
| `ui/settings` (3) | `XHamsterPreferencesDialog.kt`, `XHamsterPrivacyScreen.kt`, `XHamsterSettingsScreen.kt` |
| `ui/shorts` (3) | `XHamsterMomentsScreen.kt`, `XHamsterShortsPlayer.kt`, `XHamsterTagShortsScreen.kt` |
| `ui/video` (4) | `XHamsterVideoActions.kt`, `XHamsterVideoPlayer.kt`, `XHamsterVideoScreen.kt`, `XHamsterVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `XHamsterAccountRoute`, `XHamsterAccountSettingsRoute`, `XHamsterCategoriesRoute`, `XHamsterCategoryRoute`, `XHamsterChannelsRoute`, `XHamsterCollectionRoute`, `XHamsterCreatorsRoute`, `XHamsterDashboardRoute`, `XHamsterGalleryRoute`, `XHamsterHistoryRoute`, `XHamsterHomeRoute`, `XHamsterLibraryRoute`, `XHamsterMomentsRoute`, `XHamsterPhotosRoute`, `XHamsterPrivacyRoute`, `XHamsterProfileRoute`, `XHamsterSearchRoute`, `XHamsterSettingsHubRoute`, `XHamsterSettingsRoute`, `XHamsterStarsRoute`, `XHamsterTagShortsRoute`, `XHamsterTopCreatorVideosRoute`, `XHamsterVideoRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoCode`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=yes, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: yes
- `SiteVideoGridLayout`: yes
- `SiteVideoMetaRow`: yes
- `SiteVideoInfoBox`: no
- `SiteVideoTags`: yes
- `SiteVideoActionBar`: yes
- `SiteHistoryScreen`: yes
- `SiteHubConfig`: yes
- `LoginLockedScreen`: no
- `LoginLockedContent`: yes
- `CloudflareManager`: no
- `SitePagedListViewModel`: no
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: yes

## 4. Networking, parsing & account

URL literals in constants: `https://$text`

Parser files: `data/parser/XHamsterEntityParser.kt`, `data/parser/XHamsterListsParser.kt`, `data/parser/XHamsterMomentsParser.kt`, `data/parser/XHamsterParser.kt`

Parser functions (first 18): `walk`, `findArray`, `findObjectWithKey`, `humanize`, `pathOf`, `doc`, `imgUrl`, `nextUrl`, `parseHtmlVideoList`, `add`, `channelFrom`, `channelsFrom`, `parseChannels`, `creatorFrom`, `parseCreators`, `scan`, `galleryFrom`, `parseGalleries`

Remote/repository files: `data/remote/XHamsterAccountRepo.kt`, `data/remote/XHamsterAuth.kt`, `data/remote/XHamsterCookieJar.kt`, `data/remote/XHamsterMomentsRepo.kt`, `data/remote/XHamsterNetwork.kt`, `data/remote/XHamsterPrefsRepo.kt`, `data/remote/XHamsterRepo.kt`, `data/remote/XHamsterService.kt`, `data/remote/XHamsterStreamResolver.kt`, `data/remote/XHamsterUserRepo.kt`, `data/repository/XHamsterHistoryRepo.kt`, `data/repository/XHamsterHistoryStore.kt`

Auth/account files: `common/XHamsterSession.kt`, `data/remote/XHamsterAccountRepo.kt`, `data/remote/XHamsterAuth.kt`, `ui/account/XHamsterAccountScreen.kt`, `ui/entities/XHamsterAccountEditor.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- 183 base string key(s) missing from `values-ja` for `strings_site_xhamster.xml` (Android falls back to default `values`).
- 183 base string key(s) missing from `values-zh-rCN` for `strings_site_xhamster.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/XHamster` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
