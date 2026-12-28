# CandidShiny — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.CandidShiny`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/CandidShiny/common/CandidShinyDescriptor.kt`  
**Account surface:** none found in static scan

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `CandidShiny` · `SiteType.CANDIDSHINY` |
| Category / kind | `AMATEUR_CAM` · Amateur / cam video |
| Default URLs | `"https://candidshiny.com"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `true` |
| Download folder / check-in key | `"CandidShiny"` / `"candidshiny"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=true, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 33 |
| Strings | `strings_site_candidshiny.xml` — base 26, en 26, ja 26, zh-rCN 26 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `common` (4) | `CandidShinyConstants.kt`, `CandidShinyDescriptor.kt`, `CandidShinyImageLoader.kt`, `CandidShinySettings.kt` |
| `data/local` (3) | `CandidShinyDatabase.kt`, `CandidShinyHistoryDao.kt`, `CandidShinyHistoryEntity.kt` |
| `data/model` (1) | `CandidShinyModels.kt` |
| `data/parser` (1) | `CandidShinyParser.kt` |
| `data/remote` (6) | `CandidShinyByse.kt`, `CandidShinyNetwork.kt`, `CandidShinyPeePlayer.kt`, `CandidShinyRepo.kt`, `CandidShinyService.kt`, `CandidShinyStreamResolver.kt` |
| `data/repository` (2) | `CandidShinyHistoryRepo.kt`, `CandidShinyHistoryStore.kt` |
| `di` (1) | `CandidShinyModule.kt` |
| `ui/history` (2) | `CandidShinyHistoryScreen.kt`, `CandidShinyHistoryViewModel.kt` |
| `ui/home` (6) | `CandidShinyCategoriesScreen.kt`, `CandidShinyHomeScreen.kt`, `CandidShinyListScreen.kt`, `CandidShinyListViewModel.kt`, `CandidShinyVideoGrid.kt`, `CandidShinyWatched.kt` |
| `ui/navigation` (2) | `CandidShinyHubConfig.kt`, `CandidShinyNavHost.kt` |
| `ui/search` (1) | `CandidShinySearchScreen.kt` |
| `ui/settings` (1) | `CandidShinySettingsScreen.kt` |
| `ui/video` (3) | `CandidShinyVideoPlayer.kt`, `CandidShinyVideoScreen.kt`, `CandidShinyVideoViewModel.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `CandidShinyCategoriesRoute`, `CandidShinyHistoryRoute`, `CandidShinyHomeRoute`, `CandidShinyListRoute`, `CandidShinySearchRoute`, `CandidShinySettingsHubRoute`, `CandidShinySettingsRoute`, `CandidShinyVideoRoute`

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

URL literals in constants: `https://streamcash.to/`, `https://$EMBED_HOST/embed/$id`, `https://cdn.$EMBED_HOST/videos/$id/index.m3u8`, `https://${m.groupValues[1].lowercase()}/e/${m.groupValues[2]}`

Parser files: `data/parser/CandidShinyParser.kt`

Parser functions (first 18): `hasNext`, `parseListPage`, `parseCards`, `parseCard`, `parseCategories`, `categoryPathOf`, `parseDetail`

Remote/repository files: `data/remote/CandidShinyByse.kt`, `data/remote/CandidShinyNetwork.kt`, `data/remote/CandidShinyPeePlayer.kt`, `data/remote/CandidShinyRepo.kt`, `data/remote/CandidShinyService.kt`, `data/remote/CandidShinyStreamResolver.kt`, `data/repository/CandidShinyHistoryRepo.kt`, `data/repository/CandidShinyHistoryStore.kt`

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

- Static inventory generated from `app/src/main/java/.../SitesHub/CandidShiny` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
