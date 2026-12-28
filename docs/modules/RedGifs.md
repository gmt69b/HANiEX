# RedGifs — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.RedGifs`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/RedGifs/common/RedGifsDescriptor.kt`  
**Account surface:** session + auth/login flow + account screen

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `RedGifs` · `SiteType.REDGIFS` |
| Category / kind | `GIF_SHORTS` · GIF / shorts feed |
| Default URLs | `"https://www.redgifs.com"` |
| Cloudflare fronted flag / cloudflare package | `false` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"RedGifs"` / `"redgifs"` (immutable) |
| Layout/player settings | gridColumnsSetting=false, cardDetailSetting=false, imageSetting=false, imageCardSetting=false, shortsCardSetting=true, playerSettings=true |
| Kotlin files | 30 |
| Strings | `strings_site_redgifs.xml` — base 104, en 104, ja 0, zh-rCN 0 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (5) | `RedGifsConstants.kt`, `RedGifsDescriptor.kt`, `RedGifsImageLoader.kt`, `RedGifsSession.kt`, `RedGifsSettings.kt` |
| `data/model` (1) | `RedGifsModels.kt` |
| `data/remote` (4) | `RedGifsAuth.kt`, `RedGifsLoginFlow.kt`, `RedGifsNetwork.kt`, `RedGifsRepo.kt` |
| `di` (1) | `RedGifsModule.kt` |
| `ui/account` (4) | `RedGifsAccountExtras.kt`, `RedGifsAccountScreen.kt`, `RedGifsCaptcha.kt`, `RedGifsLoginScreen.kt` |
| `ui/browse` (1) | `RedGifsBrowseScreens.kt` |
| `ui/creator` (1) | `RedGifsCreatorScreen.kt` |
| `ui/feed` (3) | `RedGifsFeedContent.kt`, `RedGifsFeedScreens.kt`, `RedGifsFilters.kt` |
| `ui/home` (1) | `RedGifsHomeScreen.kt` |
| `ui/images` (1) | `RedGifsImagesScreen.kt` |
| `ui/navigation` (3) | `RedGifsActions.kt`, `RedGifsHubConfig.kt`, `RedGifsNavHost.kt` |
| `ui/niche` (1) | `RedGifsNicheScreen.kt` |
| `ui/search` (1) | `RedGifsSearchScreen.kt` |
| `ui/settings` (1) | `RedGifsSettingsScreen.kt` |
| `ui/shorts` (2) | `RedGifsImageViewer.kt`, `RedGifsShortsPlayer.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `RedGifsAccountRoute`, `RedGifsCollectionsRoute`, `RedGifsCreatorRoute`, `RedGifsDashboardRoute`, `RedGifsEditProfileRoute`, `RedGifsFeedRoute`, `RedGifsGifRoute`, `RedGifsHomeRoute`, `RedGifsImagesRoute`, `RedGifsLoginRoute`, `RedGifsNicheRoute`, `RedGifsNichesRoute`, `RedGifsSearchRoute`, `RedGifsSettingsHubRoute`, `RedGifsSettingsRoute`, `RedGifsTagsRoute`, `RedGifsUsersRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `id`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=yes, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: no
- `SiteVideoGridLayout`: no
- `SiteVideoMetaRow`: no
- `SiteVideoInfoBox`: no
- `SiteVideoTags`: no
- `SiteVideoActionBar`: no
- `SiteHistoryScreen`: no
- `SiteHubConfig`: yes
- `LoginLockedScreen`: no
- `LoginLockedContent`: yes
- `CloudflareManager`: no
- `SitePagedListViewModel`: no
- `SiteVideoPlayer`: no
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: yes

## 4. Networking, parsing & account

URL literals in constants: `https://api.redgifs.com`, `https://auth2.redgifs.com`

Parser files: none under `data/parser` found.

Remote/repository files: `data/remote/RedGifsAuth.kt`, `data/remote/RedGifsLoginFlow.kt`, `data/remote/RedGifsNetwork.kt`, `data/remote/RedGifsRepo.kt`

Auth/account files: `common/RedGifsSession.kt`, `data/remote/RedGifsAuth.kt`, `data/remote/RedGifsLoginFlow.kt`, `ui/account/RedGifsAccountExtras.kt`, `ui/account/RedGifsAccountScreen.kt`, `ui/account/RedGifsLoginScreen.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- 104 base string key(s) missing from `values-ja` for `strings_site_redgifs.xml` (Android falls back to default `values`).
- 104 base string key(s) missing from `values-zh-rCN` for `strings_site_redgifs.xml` (Android falls back to default `values`).
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/RedGifs` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
