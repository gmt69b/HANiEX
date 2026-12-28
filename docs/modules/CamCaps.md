# CamCaps — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.CamCaps`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/CamCaps/common/CamCapsDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `CamCaps` · `SiteType.CAMCAPS` |
| Category / kind | `AMATEUR_CAM` · Amateur / cam video |
| Default URLs | `"https://camcaps.tv"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"CamCaps"` / `"camcaps"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 32 |
| Strings | `strings_site_camcaps.xml` — base 26, en 26, ja 26, zh-rCN 26 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `CamCapsConstants.kt`, `CamCapsDescriptor.kt`, `CamCapsImageLoader.kt`, `CamCapsSettings.kt` |
| `data/local` (3) | `CamCapsDatabase.kt`, `CamCapsHistoryDao.kt`, `CamCapsHistoryEntity.kt` |
| `data/model` (1) | `CamCapsModels.kt` |
| `data/parser` (1) | `CamCapsParser.kt` |
| `data/remote` (5) | `CamCapsNetwork.kt`, `CamCapsRepo.kt`, `CamCapsService.kt`, `CamCapsStreamResolver.kt`, `CamCapsWebSniffer.kt` |
| `data/repository` (2) | `CamCapsHistoryRepo.kt`, `CamCapsHistoryStore.kt` |
| `di` (1) | `CamCapsModule.kt` |
| `ui/history` (2) | `CamCapsHistoryScreen.kt`, `CamCapsHistoryViewModel.kt` |
| `ui/home` (6) | `CamCapsCategoriesScreen.kt`, `CamCapsHomeScreen.kt`, `CamCapsListScreen.kt`, `CamCapsListViewModel.kt`, `CamCapsVideoGrid.kt`, `CamCapsWatched.kt` |
| `ui/navigation` (2) | `CamCapsHubConfig.kt`, `CamCapsNavHost.kt` |
| `ui/search` (1) | `CamCapsSearchScreen.kt` |
| `ui/settings` (1) | `CamCapsSettingsScreen.kt` |
| `ui/video` (3) | `CamCapsVideoPlayer.kt`, `CamCapsVideoScreen.kt`, `CamCapsVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `CamCapsCategoriesRoute`, `CamCapsHistoryRoute`, `CamCapsHomeRoute`, `CamCapsListRoute`, `CamCapsSearchRoute`, `CamCapsSettingsHubRoute`, `CamCapsSettingsRoute`, `CamCapsVideoRoute`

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

URL literals in constants: `https://nowplay.to/`, `https://$EMBED_HOST/emb$id`

Parser files: `data/parser/CamCapsParser.kt`

Parser functions (first 18): `clean`, `hasNext`, `parseListPage`, `parseCards`, `parseCard`, `parseCategories`, `categoryPathOf`, `linkOf`, `parseDetail`

Remote/repository files: `data/remote/CamCapsNetwork.kt`, `data/remote/CamCapsRepo.kt`, `data/remote/CamCapsService.kt`, `data/remote/CamCapsStreamResolver.kt`, `data/remote/CamCapsWebSniffer.kt`, `data/repository/CamCapsHistoryRepo.kt`, `data/repository/CamCapsHistoryStore.kt`

Login status row in shared `SiteLoginStatus`: not present (falls into no-account default).

## 5. Findings & checklist

- Descriptor marks `cloudflareFronted = true` but no `cloudflare/` directory exists; confirm challenge handling is shared or stale flag.
- No module-specific unit tests found under `app/src/test`.

Deep-audit checklist (to complete and record here):
- [ ] Capture live home/list/search/detail HTML and verify URL scheme, pagination, selectors and card fields.
- [ ] Verify stream resolution hops, required headers, token lifetime and fallback servers.
- [ ] Verify account/login/session/logout flow and gate/locked screens (if account surface exists).
- [ ] Check 5:3 website cards/grids, terms/directory cards, related items ordering and shared Hanime-style detail layout.
- [ ] Verify all new/changed strings exist in all four locales and add parser/helper tests.

## 6. Evidence & change log

- Static inventory generated from `app/src/main/java/.../SitesHub/CamCaps` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
