# StrawberryFields — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.StrawberryFields`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/StrawberryFields/common/StrawberryFieldsDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Strawberry Fields` · `SiteType.STRAWBERRYFIELDS` |
| Category / kind | `GALLERY_COSPLAY` · Gallery / photo album |
| Default URLs | `"https://www.strawberry-fields.org"` |
| Cloudflare fronted flag / cloudflare package | `false` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"StrawberryFields"` / `"strawberryfields"` (immutable) |
| Layout/player settings | gridColumnsSetting=false, cardDetailSetting=false, imageSetting=true, imageCardSetting=true, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 34 |
| Strings | `strings_site_strawberryfields.xml` — base 37, en 37, ja 37, zh-rCN 37 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (5) | `StrawberryFieldsConstants.kt`, `StrawberryFieldsDescriptor.kt`, `StrawberryFieldsImageHostInterceptor.kt`, `StrawberryFieldsImageLoader.kt`, `StrawberryFieldsSettings.kt` |
| `data/local` (3) | `StrawberryFieldsDatabase.kt`, `StrawberryFieldsHistoryDao.kt`, `StrawberryFieldsHistoryEntity.kt` |
| `data/model` (1) | `StrawberryFieldsModels.kt` |
| `data/parser` (1) | `StrawberryFieldsParser.kt` |
| `data/remote` (6) | `StrawberryFieldsCookieJar.kt`, `StrawberryFieldsNetwork.kt`, `StrawberryFieldsRepo.kt`, `StrawberryFieldsService.kt`, `StrawberryFieldsStreamResolver.kt`, `StrawberryFieldsWebSniffer.kt` |
| `data/repository` (2) | `StrawberryFieldsHistoryRepo.kt`, `StrawberryFieldsHistoryStore.kt` |
| `di` (1) | `StrawberryFieldsModule.kt` |
| `ui/history` (2) | `StrawberryFieldsHistoryScreen.kt`, `StrawberryFieldsHistoryViewModel.kt` |
| `ui/home` (1) | `StrawberryFieldsHomeScreen.kt` |
| `ui/list` (3) | `StrawberryFieldsCardGrid.kt`, `StrawberryFieldsListScreen.kt`, `StrawberryFieldsListViewModel.kt` |
| `ui/navigation` (2) | `StrawberryFieldsHubConfig.kt`, `StrawberryFieldsNavHost.kt` |
| `ui/post` (5) | `StrawberryFieldsPhotoViewer.kt`, `StrawberryFieldsPhotosScreen.kt`, `StrawberryFieldsPostScreen.kt`, `StrawberryFieldsPostViewModel.kt`, `StrawberryFieldsVideoPlayer.kt` |
| `ui/search` (1) | `StrawberryFieldsSearchScreen.kt` |
| `ui/settings` (1) | `StrawberryFieldsSettingsScreen.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `StrawberryFieldsHistoryRoute`, `StrawberryFieldsHomeRoute`, `StrawberryFieldsListRoute`, `StrawberryFieldsPhotosRoute`, `StrawberryFieldsPostRoute`, `StrawberryFieldsSearchRoute`, `StrawberryFieldsSettingsHubRoute`, `StrawberryFieldsSettingsRoute`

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
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/StrawberryFieldsParser.kt`

Parser functions (first 18): `document`, `clean`, `parseListPage`, `parseCell`, `stat`, `parseNextUrl`, `parseModel`, `parseDetail`, `parseEmbed`

Remote/repository files: `data/remote/StrawberryFieldsCookieJar.kt`, `data/remote/StrawberryFieldsNetwork.kt`, `data/remote/StrawberryFieldsRepo.kt`, `data/remote/StrawberryFieldsService.kt`, `data/remote/StrawberryFieldsStreamResolver.kt`, `data/remote/StrawberryFieldsWebSniffer.kt`, `data/repository/StrawberryFieldsHistoryRepo.kt`, `data/repository/StrawberryFieldsHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/StrawberryFields` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
