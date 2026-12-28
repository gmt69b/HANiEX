# SupJav — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.SupJav`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/SupJav/common/SupJavDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `SupJav` · `SiteType.SUPJAV` |
| Category / kind | `JAV` · JAV video |
| Default URLs | `"https://supjav.com", "https://supjav.fun"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `false` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"SupJav"` / `"supjav"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 28 |
| Strings | `strings_site_supjav.xml` — base 37, en 37, ja 0, zh-rCN 0 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `SupJavConstants.kt`, `SupJavDescriptor.kt`, `SupJavImageLoader.kt`, `SupJavSettings.kt` |
| `data/local` (3) | `SupJavDatabase.kt`, `SupJavHistoryDao.kt`, `SupJavHistoryEntity.kt` |
| `data/model` (1) | `SupJavModels.kt` |
| `data/parser` (1) | `SupJavParser.kt` |
| `data/remote` (4) | `SupJavNetwork.kt`, `SupJavRepo.kt`, `SupJavService.kt`, `SupJavStreamResolver.kt` |
| `data/repository` (2) | `SupJavHistoryRepo.kt`, `SupJavHistoryStore.kt` |
| `di` (1) | `SupJavModule.kt` |
| `ui/history` (2) | `SupJavHistoryScreen.kt`, `SupJavHistoryViewModel.kt` |
| `ui/home` (3) | `SupJavHomeScreen.kt`, `SupJavListViewModel.kt`, `SupJavVideoGrid.kt` |
| `ui/navigation` (2) | `SupJavHubConfig.kt`, `SupJavNavHost.kt` |
| `ui/search` (1) | `SupJavSearchScreen.kt` |
| `ui/settings` (1) | `SupJavSettingsScreen.kt` |
| `ui/video` (3) | `SupJavVideoPlayer.kt`, `SupJavVideoScreen.kt`, `SupJavVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `SupJavHistoryRoute`, `SupJavHomeRoute`, `SupJavSearchRoute`, `SupJavSettingsHubRoute`, `SupJavSettingsRoute`, `SupJavVideoRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoCode`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=no, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: yes
- `SiteVideoGridLayout`: yes
- `SiteVideoMetaRow`: no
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

URL literals in constants: `https://lk1.supremejav.com`

Parser files: `data/parser/SupJavParser.kt`

Parser functions (first 18): `extractJavCode`, `extractCode`, `parseListPage`, `parseCard`, `parseDetail`, `links`, `rowFor`

Remote/repository files: `data/remote/SupJavNetwork.kt`, `data/remote/SupJavRepo.kt`, `data/remote/SupJavService.kt`, `data/remote/SupJavStreamResolver.kt`, `data/repository/SupJavHistoryRepo.kt`, `data/repository/SupJavHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- 37 base string key(s) missing from `values-ja` for `strings_site_supjav.xml` (Android falls back to default `values`).
- 37 base string key(s) missing from `values-zh-rCN` for `strings_site_supjav.xml` (Android falls back to default `values`).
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

- Static inventory generated from `app/src/main/java/.../SitesHub/SupJav` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
