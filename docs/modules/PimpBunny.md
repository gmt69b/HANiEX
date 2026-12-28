# PimpBunny — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.PimpBunny`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/PimpBunny/common/PimpBunnyDescriptor.kt`  
**Account surface:** account + web session + account screen

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `PimpBunny` · `SiteType.PIMPBUNNY` |
| Category / kind | `CREATOR` · Creator feed / posts |
| Default URLs | `"https://pimpbunny.com"` |
| Cloudflare fronted flag / cloudflare package | `false` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"PimpBunny"` / `"pimpbunny"` (immutable) |
| Layout/player settings | — |
| Kotlin files | 39 |
| Strings | `strings_site_pimpbunny.xml` — base 43, en 43, ja 43, zh-rCN 43 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `PimpBunnyConstants.kt`, `PimpBunnyDescriptor.kt`, `PimpBunnyImageLoader.kt`, `PimpBunnySettings.kt` |
| `data/local` (3) | `PimpBunnyDatabase.kt`, `PimpBunnyHistoryDao.kt`, `PimpBunnyHistoryEntity.kt` |
| `data/model` (1) | `PimpBunnyModels.kt` |
| `data/parser` (1) | `PimpBunnyParser.kt` |
| `data/remote` (6) | `BunnyShield.kt`, `PimpBunnyAccount.kt`, `PimpBunnyNetwork.kt`, `PimpBunnyRepo.kt`, `PimpBunnyService.kt`, `PimpBunnyWebSession.kt` |
| `data/repository` (2) | `PimpBunnyHistoryRepo.kt`, `PimpBunnyHistoryStore.kt` |
| `di` (1) | `PimpBunnyModule.kt` |
| `ui/account` (1) | `PimpBunnyAccountScreen.kt` |
| `ui/entities` (3) | `PimpBunnyEntityGrid.kt`, `PimpBunnyEntityScreen.kt`, `PimpBunnyEntityViewModel.kt` |
| `ui/history` (2) | `PimpBunnyHistoryScreen.kt`, `PimpBunnyHistoryViewModel.kt` |
| `ui/home` (6) | `PimpBunnyHomeScreen.kt`, `PimpBunnyListScreen.kt`, `PimpBunnyListViewModel.kt`, `PimpBunnyProfileHeader.kt`, `PimpBunnyVideoGrid.kt`, `PimpBunnyWatched.kt` |
| `ui/navigation` (2) | `PimpBunnyHubConfig.kt`, `PimpBunnyNavHost.kt` |
| `ui/search` (1) | `PimpBunnySearchScreen.kt` |
| `ui/settings` (1) | `PimpBunnySettingsScreen.kt` |
| `ui/video` (5) | `PimpBunnyAccountActions.kt`, `PimpBunnyModelRow.kt`, `PimpBunnyVideoPlayer.kt`, `PimpBunnyVideoScreen.kt`, `PimpBunnyVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `PimpBunnyAccountRoute`, `PimpBunnyEntityRoute`, `PimpBunnyHistoryRoute`, `PimpBunnyHomeRoute`, `PimpBunnyListRoute`, `PimpBunnySearchRoute`, `PimpBunnySettingsHubRoute`, `PimpBunnySettingsRoute`, `PimpBunnyVideoRoute`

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
- `SitePagedListViewModel`: no
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/PimpBunnyParser.kt`

Parser functions (first 18): `nextUrl`, `pathOf`, `parseVideoCard`, `parseVideoCards`, `parseProfile`, `parseListPage`, `parseEntityPage`, `source`, `props`, `parseSources`, `titledLinks`, `parseModels`, `parseSubscribeButtons`, `parseUser`, `parseSubscriptions`, `parseDetail`

Remote/repository files: `data/remote/BunnyShield.kt`, `data/remote/PimpBunnyAccount.kt`, `data/remote/PimpBunnyNetwork.kt`, `data/remote/PimpBunnyRepo.kt`, `data/remote/PimpBunnyService.kt`, `data/remote/PimpBunnyWebSession.kt`, `data/repository/PimpBunnyHistoryRepo.kt`, `data/repository/PimpBunnyHistoryStore.kt`

Auth/account files: `data/remote/PimpBunnyAccount.kt`, `data/remote/PimpBunnyWebSession.kt`, `ui/account/PimpBunnyAccountScreen.kt`, `ui/video/PimpBunnyAccountActions.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/PimpBunny` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
