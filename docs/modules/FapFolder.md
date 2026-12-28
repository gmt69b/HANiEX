# FapFolder — module analysis

**Audit level:** Static source inventory (deep live verification pending)  
**Package:** `com.yenaly.han1meviewer.SitesHub.FapFolder`  
**Descriptor:** `main/java/com/yenaly/han1meviewer/SitesHub/FapFolder/common/FapFolderDescriptor.kt`  
**Account surface:** cookies + login screen + account

## 1. Snapshot

| Item | Value |
|---|---|
| Display name / SiteType | `FapFolder` · `SiteType.FAPFOLDER` |
| Category / kind | `CREATOR` · Creator feed / posts |
| Default URLs | `"https://fapfolder.club/"` |
| Cloudflare fronted flag / cloudflare package | `true` / no |
| Supports subscriptions tab | `true` |
| Uses Pages tab (browse grid) | `false` |
| Download folder / check-in key | `"FapFolder"` / `"fapfolder"` (immutable) |
| Layout/player settings | gridColumnsSetting=true, cardDetailSetting=false, imageSetting=true, imageCardSetting=false, shortsCardSetting=false, playerSettings=true |
| Kotlin files | 86 |
| Strings | `strings_sites_common.xml` — base 269, en 269, ja 105, zh-rCN 105 |
| Tests | none found in `app/src/test` |

## 2. Source map

| Area | Files |
|---|---|
| `(root)` (1) | `FapFolderSiteType.kt` |
| `common` (5) | `FapFolderConstants.kt`, `FapFolderDescriptor.kt`, `FapFolderHeaders.kt`, `FapFolderSecurePrefs.kt`, `FapFolderUrlUtils.kt` |
| `data/local` (9) | `FapFolderCookieManager.kt`, `FapFolderDatabase.kt`, `FapFolderHistoryEntity.kt`, `FapFolderHistoryRepo.kt`, `FapFolderHostoryDao.kt`, `FapFolderProfileCache.kt`, `FapFolderSearchHelper.kt`, `FapFolderSearchHistoryRepo.kt` … (+1) |
| `data/model` (3) | `FapFolderModelCompat.kt`, `FapFolderModels.kt`, `FapFolderSearchModels.kt` |
| `data/parser` (12) | `FapFolderAlbumParser.kt`, `FapFolderAutoCompleteParser.kt`, `FapFolderCommentParser.kt`, `FapFolderFollowedCommunitiesParser.kt`, `FapFolderGroupParser.kt`, `FapFolderHomeExtrasParser.kt`, `FapFolderHtmlUtils.kt`, `FapFolderLightboxParser.kt` … (+4) |
| `data/remote` (8) | `FapFolderAccountRepo.kt`, `FapFolderAuthRepo.kt`, `FapFolderCookieJar.kt`, `FapFolderFeedPaging.kt`, `FapFolderNetwork.kt`, `FapFolderNetworkRepo.kt`, `FapFolderService.kt`, `FapFolderSessionGuard.kt` |
| `di` (1) | `FapFolderModule.kt` |
| `ui/account` (2) | `FapFolderAccountScreen.kt`, `FapFolderAccountSettingsScreen.kt` |
| `ui/album` (2) | `FapFolderAlbumScreen.kt`, `FapFolderAlbumViewModel.kt` |
| `ui/components` (6) | `FapFolderCommentCard.kt`, `FapFolderFeedPlaceholders.kt`, `FapFolderImageFolderGate.kt`, `FapFolderImageLightboxDialog.kt`, `FapFolderInteractivePostCard.kt`, `FapFolderPostCard.kt` |
| `ui/followed` (2) | `FapFolderFollowedCommunitiesScreen.kt`, `FapFolderFollowedCommunitiesViewModel.kt` |
| `ui/gate` (1) | `FapFolderGateScreen.kt` |
| `ui/group` (2) | `FapFolderGroupScreen.kt`, `FapFolderGroupViewModel.kt` |
| `ui/hashtag` (2) | `FapFolderHashtagScreen.kt`, `FapFolderHashtagViewModel.kt` |
| `ui/history` (2) | `FapFolderHistoryScreen.kt`, `FapFolderHistoryViewModel.kt` |
| `ui/home` (3) | `FapFolderHomeScreen.kt`, `FapFolderHomeSidebarWidgets.kt`, `FapFolderHomeViewModel.kt` |
| `ui/login` (2) | `FapFolderLoginScreen.kt`, `FapFolderRegisterScreen.kt` |
| `ui/navigation` (4) | `FapFolderHubConfig.kt`, `FapFolderNavBridge.kt`, `FapFolderNavHost.kt`, `FapFolderRoutes.kt` |
| `ui/post` (5) | `FapFolderImagePostSection.kt`, `FapFolderPostComments.kt`, `FapFolderPostDetailScreen.kt`, `FapFolderPostDetailViewModel.kt`, `FapFolderVideoPostSection.kt` |
| `ui/preview` (1) | `FapFolderPreviewData.kt` |
| `ui/profile` (2) | `FapFolderProfileScreen.kt`, `FapFolderProfileViewModel.kt` |
| `ui/saved` (2) | `FapFolderSavedScreen.kt`, `FapFolderSavedViewModel.kt` |
| `ui/search` (3) | `FapFolderSearchHistoryScreen.kt`, `FapFolderSearchScreen.kt`, `FapFolderSearchViewModel.kt` |
| `ui/settings` (2) | `FapFolderCookiesScreen.kt`, `FapFolderSettingsHubScreen.kt` |
| `ui/video` (4) | `FapFolderLightBoxChain.kt`, `FapFolderProgressStore.kt`, `FapFolderVideoPlayerScreen.kt`, `FapFolderVideoPlaylist.kt` |

## 3. Navigation & surfaces

Routes declared in the module: `FapFolderAccountRoute`, `FapFolderAccountSettingsRoute`, `FapFolderAlbumRoute`, `FapFolderCookiesRoute`, `FapFolderFollowedCommunitiesRoute`, `FapFolderGateRoute`, `FapFolderGroupRoute`, `FapFolderHashtagRoute`, `FapFolderHistoryRoute`, `FapFolderHomeRoute`, `FapFolderImageFolderRoute`, `FapFolderLoginRoute`, `FapFolderPostRoute`, `FapFolderPrivacyRoute`, `FapFolderProfileRoute`, `FapFolderRegisterRoute`, `FapFolderSavedRoute`, `FapFolderSearchHistoryRoute`, `FapFolderSearchRoute`, `FapFolderSettingsRoute`

`SiteBehavior` fields wired in descriptor: `homeRoute`, `videoRoute`, `slugOrId`, `autoPlay`, `videoRouteFull`, `slugOrId`, `autoPlay`, `searchRoute`, `query`, `navHost`, `activity`, `navigator`, `navigationState`, `onDestinationChanged`

Descriptor hooks: deep link=no, drawer sections=yes.

Shared UI usage (static):

- `SiteVideoCard`: no
- `SiteVideoGridLayout`: no
- `SiteVideoMetaRow`: no
- `SiteVideoInfoBox`: no
- `SiteVideoTags`: no
- `SiteVideoActionBar`: yes
- `SiteHistoryScreen`: no
- `SiteHubConfig`: yes
- `LoginLockedScreen`: no
- `LoginLockedContent`: no
- `CloudflareManager`: no
- `SitePagedListViewModel`: no
- `SiteVideoPlayer`: no
- `SitePhotoViewer`: no
- `SiteShortsPlayer`: no

## 4. Networking, parsing & account

URL literals in constants: `https://fap.onl/uploads/`

Parser files: `data/parser/FapFolderAlbumParser.kt`, `data/parser/FapFolderAutoCompleteParser.kt`, `data/parser/FapFolderCommentParser.kt`, `data/parser/FapFolderFollowedCommunitiesParser.kt`, `data/parser/FapFolderGroupParser.kt`, `data/parser/FapFolderHomeExtrasParser.kt`, `data/parser/FapFolderHtmlUtils.kt`, `data/parser/FapFolderLightboxParser.kt`, `data/parser/FapFolderPostParser.kt`, `data/parser/FapFolderProfileParser.kt`, `data/parser/FapFolderSearchParser.kt`, `data/parser/FapFolderSessionParser.kt`

Parser functions (first 18): `parseStreamAttrs`, `hasSeeMore`, `parseAlbumPageFromHtml`, `parseAlbum`, `parseAlbumFromHtml`, `parsePhotoTiles`, `defaultAlbumGet`, `fallbackUploadsBase`, `parse`, `fallbackFor`, `parseComments`, `parseComment`, `parseAuthor`, `parseCommentReactions`, `parseCommentAttachments`, `parseCommentsFromHtml`, `parseCommentFilterLabel`, `defaultFilterValue`

Remote/repository files: `data/remote/FapFolderAccountRepo.kt`, `data/remote/FapFolderAuthRepo.kt`, `data/remote/FapFolderCookieJar.kt`, `data/remote/FapFolderFeedPaging.kt`, `data/remote/FapFolderNetwork.kt`, `data/remote/FapFolderNetworkRepo.kt`, `data/remote/FapFolderService.kt`, `data/remote/FapFolderSessionGuard.kt`

Auth/account files: `data/local/FapFolderSessionCache.kt`, `data/parser/FapFolderSessionParser.kt`, `data/remote/FapFolderAccountRepo.kt`, `data/remote/FapFolderAuthRepo.kt`, `data/remote/FapFolderSessionGuard.kt`, `ui/account/FapFolderAccountScreen.kt`, `ui/account/FapFolderAccountSettingsScreen.kt`, `ui/login/FapFolderLoginScreen.kt`

Login status row in shared `SiteLoginStatus`: present.

## 5. Findings & checklist

- 164 base string key(s) missing from `values-ja` for `strings_sites_common.xml` (Android falls back to default `values`).
- 164 base string key(s) missing from `values-zh-rCN` for `strings_sites_common.xml` (Android falls back to default `values`).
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

- Static inventory generated from `app/src/main/java/.../SitesHub/FapFolder` at branch `feature` (2026-12-28).
- No module code changes recorded in this documentation pass unless noted above.
