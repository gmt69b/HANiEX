# Wumaobi — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.Wumaobi`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/Wumaobi/common/WumaobiDescriptor.kt`  
**Account surface:** auth + account screen

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Wumaobi` · `SiteType.WUMAOBI` |
| Category / kind | `JAV` · JAV video |
| Default URLs | `"https://wumaobi.com", "https://baihuse.com", "https://paipancon.com", "https://shavedjav.com",` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"Wumaobi"` / `"wumaobi"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 38 |
| Strings | `strings_site_wumaobi.xml` — base 48, en 48, ja 0, zh-rCN 0 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (5) | `WumaobiConstants.kt`, `WumaobiDescriptor.kt`, `WumaobiImageLoader.kt`, `WumaobiSettings.kt`, `WumaobiTranslation.kt` |
| `data/local` (3) | `WumaobiDatabase.kt`, `WumaobiHistoryDao.kt`, `WumaobiHistoryEntity.kt` |
| `data/model` (1) | `WumaobiModels.kt` |
| `data/parser` (1) | `WumaobiParser.kt` |
| `data/remote` (5) | `WumaobiAuth.kt`, `WumaobiCookieJar.kt`, `WumaobiNetwork.kt`, `WumaobiRepo.kt`, `WumaobiService.kt` |
| `data/repository` (2) | `WumaobiHistoryRepo.kt`, `WumaobiHistoryStore.kt` |
| `di` (1) | `WumaobiModule.kt` |
| `ui/account` (1) | `WumaobiAccountScreen.kt` |
| `ui/favorites` (3) | `WumaobiFavFolderScreen.kt`, `WumaobiFavoritesScreen.kt`, `WumaobiFavoritesViewModel.kt` |
| `ui/history` (2) | `WumaobiHistoryScreen.kt`, `WumaobiHistoryViewModel.kt` |
| `ui/home` (6) | `WumaobiBrowseScreen.kt`, `WumaobiEntityViewModel.kt`, `WumaobiHomeScreen.kt`, `WumaobiListScreen.kt`, `WumaobiListViewModel.kt`, `WumaobiVideoGrid.kt` |
| `ui/navigation` (2) | `WumaobiHubConfig.kt`, `WumaobiNavHost.kt` |
| `ui/search` (1) | `WumaobiSearchScreen.kt` |
| `ui/settings` (1) | `WumaobiSettingsScreen.kt` |
| `ui/video` (4) | `WumaobiFavoriteControl.kt`, `WumaobiVideoPlayer.kt`, `WumaobiVideoScreen.kt`, `WumaobiVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `WumaobiAccountRoute`, `WumaobiBrowseRoute`, `WumaobiFavFolderRoute`, `WumaobiFavoritesRoute`, `WumaobiHistoryRoute`, `WumaobiHomeRoute`, `WumaobiListRoute`, `WumaobiSearchRoute`, `WumaobiSettingsHubRoute`, `WumaobiSettingsRoute`, `WumaobiVideoRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoCode`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=yes, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: yes
- `SiteVideoGridLayout`: yes
- `SiteVideoMetaRow`: yes
- `SiteVideoInfoBox`: yes
- `SiteVideoTags`: yes
- `SiteVideoActionBar`: yes
- `SiteHistoryScreen`: yes
- `SiteHubConfig`: yes
- `LoginLockedScreen`: no
- `LoginLockedContent`: no
- `CloudflareManager`: no
- `SitePagedListViewModel`: yes
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/WumaobiParser.kt`

Parser functions (first 18): `jsField`, `jsFlag`, `jsUnescape`, `hasNext`, `rawPath`, `parseListPage`, `parseCard`, `parseCategoryPane`, `parseActresses`, `link`, `parseSources`, `parseDetail`, `parseFavFolders`

Remote/repository files: `data/remote/WumaobiAuth.kt`, `data/remote/WumaobiCookieJar.kt`, `data/remote/WumaobiNetwork.kt`, `data/remote/WumaobiRepo.kt`, `data/remote/WumaobiService.kt`, `data/repository/WumaobiHistoryRepo.kt`, `data/repository/WumaobiHistoryStore.kt`

Auth/account files: `data/remote/WumaobiAuth.kt`, `ui/account/WumaobiAccountScreen.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- 48 base string key(s) missing from `values-ja` for `strings_site_wumaobi.xml` (Android falls back to default `values`).
- 48 base string key(s) missing from `values-zh-rCN` for `strings_site_wumaobi.xml` (Android falls back to default `values`).
- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/Wumaobi` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
