# Porting Han1meViewer upstream changes into HANiEX

Paths are relative to `app/src/main/java/com/yenaly/han1meviewer/`.
`H1/` means `SitesHub/Hanime1/`.

## How to use
1. List what changed: `git diff --stat <last-ported>..origin/main` in Han1meViewer.
2. Find each file below. Port the change by hand; do not copy whole files.
3. Record the upstream commit at the bottom.

## 1. Base files that differ from upstream (never overwrite)

| Upstream | HANiEX | Keep in HANiEX |
|---|---|---|
| ui/player/video/PlayerGestureLayer.kt | ui/player/video/PlayerGestureLayer.kt | `onDoubleTap(xFraction)`, `doubleTapEnabled`, `brightnessEnabled`, `volumeEnabled`. Also used by all shared site controls |
| ui/component/video/VideoCommentCard.kt | ui/component/SiteCommentCard.kt (design) and ui/component/VideoCommentCard.kt (adapter) | Put layout changes in SiteCommentCard; only map new data in VideoCommentCard |

After a gesture or comment card change, check Hanime1 and one other site.

## 2. Shared files (a change here reaches other sites)

Same path in both projects unless shown.

- ui/player/video/PlayerControls.kt: top bar, bottom bar, center area (also used by SitePlayerOverlay)
- ui/player/video/PlayerGestureIndicator.kt, PlayerSlider.kt, PlayerSideSheets.kt
- ui/player/PlayerError.kt: error reasons, also used by SiteVideoPlayer
- ui/player/PlayerDefaults.kt, PlayerUtils.kt, PlayerUiState.kt
- ui/component/filter/KeywordMask.kt, logic/filter/KeywordFilter.kt
- ui/component/list/LoadMoreFooter.kt -> ui/component/LoadMoreFooter.kt
- ui/component/video/VideoCardItem.kt -> ui/component/VideoCardItem.kt
- ui/component/dialog/CommentDialog.kt -> ui/component/CommentDialog.kt
- ui/component/notification/UnreadNotificationBadge.kt -> ui/component/UnreadNotificationBadge.kt
- logic/state/PagedList.kt, ui/viewmodel/PagedListLoader.kt
- ui/video/screen/VideoTabsContent.kt -> H1/ui/screen/video/VideoTabsContent.kt (tabs used by every site)

## 3. Hanime1 only (other sites do NOT get these)

| Upstream | HANiEX |
|---|---|
| ui/player/video/HanimeVideoPlayer.kt | same path |
| ui/player/HanimePlayerController.kt | same path |
| ui/player/video/KeyframeCountdown.kt | same path |
| ui/video/VideoRoute.kt | H1/ui/navigation/main/VideoRoute.kt |
| ui/video/screen/VideoRoute{Actions,Content,HostScreen}.kt | H1/ui/screen/video/ |
| ui/video/screen/VideoTabScreens.kt, VideoIntroductionScreen.kt, VideoCollapsingHeader.kt | H1/ui/screen/video/ |
| ui/comment/screen/*.kt | H1/ui/screen/video/ |
| ui/comment/viewmodel/*.kt | H1/ui/viewmodel/ |
| ui/comment/PreviewCommentRoute.kt | H1/ui/navigation/main/ |
| ui/comment/history/*Screen.kt | H1/ui/screen/notification/ |
| ui/comment/history/*ViewModel.kt | H1/ui/viewmodel/ |
| ui/notification/NotificationRouteScreen.kt | H1/ui/screen/notification/ |
| ui/notification/NotificationViewModel.kt | H1/ui/viewmodel/ |
| logic/{CommentReplyParser,NotificationParser,UserCommentHistoryParser}.kt | H1/logic/ |
| logic/session/NotificationCenter.kt | H1/logic/NotificationCenter.kt |
| logic/model/, logic/network/service/ | H1/logic/model/, H1/logic/network/service/ |

If a Hanime1 player or page fix should reach other sites too, also check:

- ui/component/player/SiteVideoPlayer.kt and SitePlayerOverlay.kt (other sites' player)
- ui/component/player/MpvInlinePlayer.kt
- ui/component/CollapsingPlayerLayout.kt (their version of the collapsing header)
- ui/component/SiteVideoPage.kt (their tabs, comments and related videos)

## 4. HANiEX-only base files (no upstream match)
- ui/component/SiteVideoPage.kt: SiteVideoTabsPage, SiteVideoBody, SiteVideoGridBody, SiteCommentsPage
- ui/component/SiteCommentCard.kt
- ui/component/player/SiteVideoPlayer.kt, SitePlayerOverlay.kt

## 5. Strings and other notes
- Upstream uses one `strings.xml` per language; HANiEX splits them into `strings_*.xml`. Search by key name before adding, to avoid duplicate resources.
- Counted strings are `<plurals>` in HANiEX.
- Upstream destructuring `[a, b]` was not ported; write `(a, b)`.

## Last ported
- Upstream main: cecd57e8 (tests and project files skipped)
