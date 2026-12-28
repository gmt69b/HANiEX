# XXXParodyHD — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.XXXParodyHD`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/XXXParodyHD/common/XXXParodyHDDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `XXXParodyHD` · `SiteType.XXXPARODYHD` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://xxxparodyhd.net"` |
| Cloudflare fronted flag / cloudflare package | `false` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"XXXParodyHD"` / `"xxxparodyhd"` (immutable) |
| Layout/player settings | — |
| Kotlin files | 34 |
| Strings | `strings_site_xxxparodyhd.xml` — base 40, en 40, ja 40, zh-rCN 40 |
| Tests | `test/java/com/yenaly/han1meviewer/SitesHub/XXXParodyHD/XXXParodyHDParsingTest.kt` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `XXXParodyHDConstants.kt`, `XXXParodyHDDescriptor.kt`, `XXXParodyHDImageLoader.kt`, `XXXParodyHDSettings.kt` |
| `data/local` (3) | `XXXParodyHDDatabase.kt`, `XXXParodyHDHistoryDao.kt`, `XXXParodyHDHistoryEntity.kt` |
| `data/model` (1) | `XXXParodyHDModels.kt` |
| `data/parser` (1) | `XXXParodyHDParser.kt` |
| `data/remote` (6) | `XXXParodyHDExtractors.kt`, `XXXParodyHDNetwork.kt`, `XXXParodyHDPeePlayer.kt`, `XXXParodyHDRepo.kt`, `XXXParodyHDService.kt`, `XXXParodyHDStreamResolver.kt` |
| `data/repository` (2) | `XXXParodyHDHistoryRepo.kt`, `XXXParodyHDHistoryStore.kt` |
| `di` (1) | `XXXParodyHDModule.kt` |
| `ui/browse` (2) | `XXXParodyHDTermsScreen.kt`, `XXXParodyHDTermsViewModel.kt` |
| `ui/history` (2) | `XXXParodyHDHistoryScreen.kt`, `XXXParodyHDHistoryViewModel.kt` |
| `ui/home` (5) | `XXXParodyHDHomeScreen.kt`, `XXXParodyHDListScreen.kt`, `XXXParodyHDListViewModel.kt`, `XXXParodyHDVideoGrid.kt`, `XXXParodyHDWatched.kt` |
| `ui/navigation` (2) | `XXXParodyHDHubConfig.kt`, `XXXParodyHDNavHost.kt` |
| `ui/search` (1) | `XXXParodyHDSearchScreen.kt` |
| `ui/settings` (1) | `XXXParodyHDSettingsScreen.kt` |
| `ui/video` (3) | `XXXParodyHDVideoPlayer.kt`, `XXXParodyHDVideoScreen.kt`, `XXXParodyHDVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `XXXParodyHDHistoryRoute`, `XXXParodyHDHomeRoute`, `XXXParodyHDListRoute`, `XXXParodyHDSearchRoute`, `XXXParodyHDSettingsHubRoute`, `XXXParodyHDSettingsRoute`, `XXXParodyHDTermsRoute`, `XXXParodyHDVideoRoute`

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

Parser files: `data/parser/XXXParodyHDParser.kt`

Parser functions (first 18): `hostOf`, `normalizeImageUrl`, `hasNext`, `parseCard`, `parseListPage`, `parseJsonLd`, `parseIsoDuration`, `parseClockDuration`, `linksInRow`, `parseEmbeds`, `parseDownloads`, `parseRelated`, `termOptions`, `parseTermsPage`, `parseDetail`

Remote/repository files: `data/remote/XXXParodyHDExtractors.kt`, `data/remote/XXXParodyHDNetwork.kt`, `data/remote/XXXParodyHDPeePlayer.kt`, `data/remote/XXXParodyHDRepo.kt`, `data/remote/XXXParodyHDService.kt`, `data/remote/XXXParodyHDStreamResolver.kt`, `data/repository/XXXParodyHDHistoryRepo.kt`, `data/repository/XXXParodyHDHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- No static red flags detected by the automated inventory; live-site audit still required.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/XXXParodyHD` at branch `feature` (2026-12-28).
- Existing tests listed in Snapshot; CI workflow runs debug APK compile, not unit tests.
- No module code changes recorded in this documentation pass unless noted above.
