# PornHub — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.PornHub`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/PornHub/common/PornHubDescriptor.kt`  
**Account surface:** auth + web login + account screen

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `Pornhub` · `SiteType.PORNHUB` |
| Category / kind | `VIDEO_PLATFORM` · Video tube / platform |
| Default URLs | `"https://www.pornhub.com"` |
| Cloudflare fronted flag / cloudflare package | `false` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"Pornhub"` / `"pornhub"` (immutable) |
| Layout/player settings | — |
| Kotlin files | 48 |
| Strings | `strings_site_pornhub.xml` — base 56, en 56, ja 56, zh-rCN 56 |
| Tests | `test/java/com/yenaly/han1meviewer/SitesHub/PornHub/PornHubCardParserTest.kt`, `test/java/com/yenaly/han1meviewer/SitesHub/PornHub/PornHubChannelParserTest.kt`, `test/java/com/yenaly/han1meviewer/SitesHub/PornHub/PornHubProfileParserTest.kt` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (6) | `PornHubAuth.kt`, `PornHubConstants.kt`, `PornHubDescriptor.kt`, `PornHubImageLoader.kt`, `PornHubSessionWarmup.kt`, `PornHubSettings.kt` |
| `data/local` (3) | `PornHubDatabase.kt`, `PornHubHistoryDao.kt`, `PornHubHistoryEntity.kt` |
| `data/model` (2) | `PornHubAccountModels.kt`, `PornHubModels.kt` |
| `data/parser` (2) | `PornHubAccountParser.kt`, `PornHubParser.kt` |
| `data/remote` (3) | `PornHubNetwork.kt`, `PornHubRepo.kt`, `PornHubService.kt` |
| `data/repository` (2) | `PornHubHistoryRepo.kt`, `PornHubHistoryStore.kt` |
| `di` (1) | `PornHubModule.kt` |
| `ui/account` (1) | `PornHubAccountScreen.kt` |
| `ui/history` (2) | `PornHubHistoryScreen.kt`, `PornHubHistoryViewModel.kt` |
| `ui/home` (6) | `PornHubCategoriesScreen.kt`, `PornHubHomeScreen.kt`, `PornHubListScreen.kt`, `PornHubListViewModel.kt`, `PornHubVideoGrid.kt`, `PornHubWatched.kt` |
| `ui/library` (3) | `PornHubLibraryScreen.kt`, `PornHubNotificationsScreen.kt`, `PornHubNotificationsViewModel.kt` |
| `ui/login` (1) | `PornHubWebLogin.kt` |
| `ui/navigation` (3) | `PornHubChannelOpener.kt`, `PornHubHubConfig.kt`, `PornHubNavHost.kt` |
| `ui/performers` (2) | `PornHubPerformersScreen.kt`, `PornHubPerformersViewModel.kt` |
| `ui/profile` (3) | `PornHubGifs.kt`, `PornHubProfileScreen.kt`, `PornHubProfileViewModel.kt` |
| `ui/search` (1) | `PornHubSearchScreen.kt` |
| `ui/settings` (1) | `PornHubSettingsScreen.kt` |
| `ui/video` (6) | `PornHubChannelCard.kt`, `PornHubVideoActions.kt`, `PornHubVideoExtras.kt`, `PornHubVideoPlayer.kt`, `PornHubVideoScreen.kt`, `PornHubVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `PornHubAccountRoute`, `PornHubCategoriesRoute`, `PornHubHistoryRoute`, `PornHubHomeRoute`, `PornHubLibraryRoute`, `PornHubListRoute`, `PornHubNotificationsRoute`, `PornHubPerformersRoute`, `PornHubSearchRoute`, `PornHubSettingsHubRoute`, `PornHubSettingsRoute`, `PornHubVideoRoute`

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
- `LoginLockedContent`: yes
- `CloudflareManager`: no
- `SitePagedListViewModel`: no
- `SiteVideoPlayer`: yes
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: yes

## 4. Networking, parsing & account

No URL constants extracted by static scan (check site constants/network files).

Parser files: `data/parser/PornHubAccountParser.kt`, `data/parser/PornHubParser.kt`

Parser functions (first 18): `parseUsername`, `parseNotifications`, `explainNoFeed`, `parseListPage`, `parseCards`, `durationOf`, `viewsOf`, `ratingOf`, `languageOf`, `addedOf`, `channelOf`, `parseCard`, `parseLooseCards`, `detectBlock`, `explainEmpty`, `coverOf`, `extractFlashvars`, `qualitiesOf`

Remote/repository files: `data/remote/PornHubNetwork.kt`, `data/remote/PornHubRepo.kt`, `data/remote/PornHubService.kt`, `data/repository/PornHubHistoryRepo.kt`, `data/repository/PornHubHistoryStore.kt`

Auth/account files: `common/PornHubAuth.kt`, `common/PornHubSessionWarmup.kt`, `data/model/PornHubAccountModels.kt`, `data/parser/PornHubAccountParser.kt`, `ui/account/PornHubAccountScreen.kt`, `ui/login/PornHubWebLogin.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- No static red flags detected by the automated inventory; live-site audit still required.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/PornHub` at branch `feature` (2026-12-28).
- Existing tests listed in Snapshot; CI workflow runs debug APK compile, not unit tests.
- No module code changes recorded in this documentation pass unless noted above.
