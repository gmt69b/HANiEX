# PerverZija — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.PerverZija`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/PerverZija/common/PerverZijaDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `PerverZija` · `SiteType.PERVERZIJA` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://tube.perverzija.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"PerverZija"` / `"perverzija"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 32 |
| Strings | `strings_site_perverzija.xml` — base 28, en 28, ja 28, zh-rCN 28 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `PerverZijaConstants.kt`, `PerverZijaDescriptor.kt`, `PerverZijaImageLoader.kt`, `PerverZijaSettings.kt` |
| `data/local` (3) | `PerverZijaDatabase.kt`, `PerverZijaHistoryDao.kt`, `PerverZijaHistoryEntity.kt` |
| `data/model` (1) | `PerverZijaModels.kt` |
| `data/parser` (1) | `PerverZijaParser.kt` |
| `data/remote` (5) | `PerverZijaNetwork.kt`, `PerverZijaRepo.kt`, `PerverZijaService.kt`, `PerverZijaStreamResolver.kt`, `PerverZijaXsftk.kt` |
| `data/repository` (2) | `PerverZijaHistoryRepo.kt`, `PerverZijaHistoryStore.kt` |
| `di` (1) | `PerverZijaModule.kt` |
| `ui/history` (2) | `PerverZijaHistoryScreen.kt`, `PerverZijaHistoryViewModel.kt` |
| `ui/home` (6) | `PerverZijaBrowseScreen.kt`, `PerverZijaEntityViewModel.kt`, `PerverZijaHomeScreen.kt`, `PerverZijaListScreen.kt`, `PerverZijaListViewModel.kt`, `PerverZijaVideoGrid.kt` |
| `ui/navigation` (2) | `PerverZijaHubConfig.kt`, `PerverZijaNavHost.kt` |
| `ui/search` (1) | `PerverZijaSearchScreen.kt` |
| `ui/settings` (1) | `PerverZijaSettingsScreen.kt` |
| `ui/video` (3) | `PerverZijaVideoPlayer.kt`, `PerverZijaVideoScreen.kt`, `PerverZijaVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `PerverZijaBrowseRoute`, `PerverZijaHistoryRoute`, `PerverZijaHomeRoute`, `PerverZijaListRoute`, `PerverZijaSearchRoute`, `PerverZijaSettingsHubRoute`, `PerverZijaSettingsRoute`, `PerverZijaVideoRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `videoCode`, `resumePosition`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=no, drawer sections=yes.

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

Parser files: `data/parser/PerverZijaParser.kt`

Parser functions (first 18): `hasNext`, `parseListPage`, `parseCard`, `coverOf`, `entityPath`, `parseEntities`, `collect`, `link`, `parseDetail`, `byPath`, `isoSeconds`, `playerEmbed`, `isPlayerEmbedUrl`

Remote/repository files: `data/remote/PerverZijaNetwork.kt`, `data/remote/PerverZijaRepo.kt`, `data/remote/PerverZijaService.kt`, `data/remote/PerverZijaStreamResolver.kt`, `data/remote/PerverZijaXsftk.kt`, `data/repository/PerverZijaHistoryRepo.kt`, `data/repository/PerverZijaHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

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

- Static inventory generated from `app/src/main/java/.../SitesHub/PerverZija` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
