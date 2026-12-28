# HANiEX site module analysis

Deep module-analysis documentation for all 41 `SitesHub` descriptor modules. Each document is the source of truth for that module's contracts, account behavior, parsing/URL rules, UI alignment, audit findings and follow-up work.

## Documentation system

- Index: this file.
- Module docs: `docs/modules/<Module>.md` (one per module).
- Completed deep audits: `PornHoarder.md` — source + live-site verified (2026-12-27/28).
- Baseline static audits: the other 40 docs contain verified source inventory (descriptor, routes, source map, URLs, parsers, shared-UI usage, locale parity, tests) plus an explicit live-audit checklist. They intentionally mark live verification as pending instead of inventing selectors.
- Legacy `Hanime1` is the app's original Hanime path and is not one of the 41 `SiteDescriptor` modules.

### Required sections for a deep module audit

1. **Snapshot** — SiteType, category/kind, URLs, Cloudflare, account, bottom tab, settings, storage keys, locale/test counts.
2. **Source map** — common/data/di/ui files and where contracts live.
3. **Navigation & surfaces** — routes, `SiteBehavior` hooks, drawer/hub sections, gating (lock screens), shared UI usage.
4. **URL scheme & pagination** — exact path patterns, page formats, deep-link allow-list, search endpoints/filters.
5. **Parsing contracts** — card/list/detail/terms selectors, code extraction, related/actions, fallback selectors.
6. **Streams & downloads** — resolver hops, host extractors, headers/referers, download behavior.
7. **Account & settings** — auth/session for native login or WebView/cookie flows, login status row, logout, gated destinations, settings endpoints/uploads.
8. **UI contract alignment** — shared `SiteVideoCard`/grid, 5:3 ratios, terms cards, Hanime-style detail order, related grid, bottom tab (`usesPagesTab`).
9. **Findings & changes** — issues found, exact files, fixes, tests.
10. **Risks, gaps & change log** — runtime/unverified items, live-site quirks, follow-ups.

### Status legend

- **Deep (live verified)** — source + live responses checked; findings fixed/tracked.
- **Static inventory** — source-derived baseline; live checklist pending.

## Module index (41)

| Module | Kind | CF | Account | Tab | Audit | Doc |
|---|---|---|---|---|---|---|
| [AzNude](AzNude.md) | Video | true | no | Pages | Static inventory | `docs/modules/AzNude.md` |
| [Balbums](Balbums.md) | Gallery | true | no | — | Static inventory | `docs/modules/Balbums.md` |
| [BestBondageVideos](BestBondageVideos.md) | Fetish | true | no | Subscriptions | Static inventory | `docs/modules/BestBondageVideos.md` |
| [Blinkgirl](Blinkgirl.md) | Gallery | true | no | — | Static inventory | `docs/modules/Blinkgirl.md` |
| [Buondua](Buondua.md) | Gallery | true | no | — | Static inventory | `docs/modules/Buondua.md` |
| [CamCaps](CamCaps.md) | Amateur | true | no | Pages | Static inventory | `docs/modules/CamCaps.md` |
| [CandidShiny](CandidShiny.md) | Amateur | true | no | Pages | Static inventory | `docs/modules/CandidShiny.md` |
| [Coomer](Coomer.md) | Creator | false | no | Pages | Static inventory | `docs/modules/Coomer.md` |
| [Coser](Coser.md) | Cosplay | true | no | Pages | Static inventory | `docs/modules/Coser.md` |
| [CosplayPornTube](CosplayPornTube.md) | Cosplay | true | no | Pages | Static inventory | `docs/modules/CosplayPornTube.md` |
| [Cosplayboobs](Cosplayboobs.md) | Cosplay | true | no | Pages | Static inventory | `docs/modules/Cosplayboobs.md` |
| [Cosplaytele](Cosplaytele.md) | Cosplay | true | no | Pages | Static inventory | `docs/modules/Cosplaytele.md` |
| [FapFolder](FapFolder.md) | Creator | true | yes | Subscriptions | Static inventory | `docs/modules/FapFolder.md` |
| [FuckingSession](FuckingSession.md) | Video | true | no | Subscriptions | Static inventory | `docs/modules/FuckingSession.md` |
| [FullVideos](FullVideos.md) | Video | true | no | Pages | Static inventory | `docs/modules/FullVideos.md` |
| [HentaiMama](HentaiMama.md) | Anime | true | yes | Pages | Static inventory | `docs/modules/HentaiMama.md` |
| [HornySimp](HornySimp.md) | Video | true | no | Subscriptions | Static inventory | `docs/modules/HornySimp.md` |
| [JavDock](JavDock.md) | JAV | true | no | Subscriptions | Static inventory | `docs/modules/JavDock.md` |
| [JavGuru](JavGuru.md) | JAV | true | no | Pages | Static inventory | `docs/modules/JavGuru.md` |
| [JavMost](JavMost.md) | JAV | true | no | — | Static inventory | `docs/modules/JavMost.md` |
| [LatestLeaks](LatestLeaks.md) | Creator | true | no | Pages | Static inventory | `docs/modules/LatestLeaks.md` |
| [LeakGallery](LeakGallery.md) | Creator | false | yes | Pages | Static inventory | `docs/modules/LeakGallery.md` |
| [MissAV](MissAV.md) | JAV | true | yes | Subscriptions | Static inventory | `docs/modules/MissAV.md` |
| [OnAir](OnAir.md) | Tor | false | yes | — | Static inventory | `docs/modules/OnAir.md` |
| [PerverZija](PerverZija.md) | Video | true | no | Pages | Static inventory | `docs/modules/PerverZija.md` |
| [PimpBunny](PimpBunny.md) | Creator | false | yes | Pages | Static inventory | `docs/modules/PimpBunny.md` |
| [PornHoarder](PornHoarder.md) | Video | false | yes | Subscriptions | Deep (live) | `docs/modules/PornHoarder.md` |
| [PornHub](PornHub.md) | Video | false | yes | Pages | Static inventory | `docs/modules/PornHub.md` |
| [PornOne](PornOne.md) | Video | true | no | Pages | Static inventory | `docs/modules/PornOne.md` |
| [RedGifs](RedGifs.md) | GIF/shorts | false | yes | Subscriptions | Static inventory | `docs/modules/RedGifs.md` |
| [RouVideo](RouVideo.md) | Amateur | true | yes | Subscriptions | Static inventory | `docs/modules/RouVideo.md` |
| [Strawberry](Strawberry.md) | Tor | false | yes | — | Static inventory | `docs/modules/Strawberry.md` |
| [StrawberryFields](StrawberryFields.md) | Gallery | false | no | Pages | Static inventory | `docs/modules/StrawberryFields.md` |
| [SupJav](SupJav.md) | JAV | true | no | — | Static inventory | `docs/modules/SupJav.md` |
| [Sxyprn](Sxyprn.md) | Video | true | no | Pages | Static inventory | `docs/modules/Sxyprn.md` |
| [Thotvid](Thotvid.md) | Video | true | no | Subscriptions | Static inventory | `docs/modules/Thotvid.md` |
| [Wumaobi](Wumaobi.md) | JAV | true | yes | Pages | Static inventory | `docs/modules/Wumaobi.md` |
| [XFetish](XFetish.md) | Fetish | true | no | Pages | Static inventory | `docs/modules/XFetish.md` |
| [XHamster](XHamster.md) | Video | true | yes | Subscriptions | Static inventory | `docs/modules/XHamster.md` |
| [XXXParodyHD](XXXParodyHD.md) | Video | false | no | Pages | Static inventory | `docs/modules/XXXParodyHD.md` |
| [XXXTube](XXXTube.md) | Video | true | no | Subscriptions | Static inventory | `docs/modules/XXXTube.md` |

## Working rules

- Preserve existing sites/behavior; keep shared edits additive and descriptor-driven.
- Keep `downloadFolder` and `checkInKey` stable (on-disk/check-in/backup contracts).
- Any new/changed UI string must be added to `values`, `values-en`, `values-ja` and `values-zh-rCN`.
- Account-only pages use `SiteHubEntry.gated` in hubs/drawers and `LoginLockedScreen` on the destination screen so anonymous/deep-link access shows the lock page.
- Bottom tab: `supportsSubscriptions = true` + `usesPagesTab = true` = **Pages** grid; `usesPagesTab = false` = **My Subscriptions** (XHamster-style).
- Verify builds with the GitHub Actions `Debug APK` workflow on branch `feature`; do not create releases from module work.
- Record every audit finding and fix back into the module doc and this index.

## Static audit snapshot (2026-12-28)

- Modules: 41 descriptors.
- Cloudflare flag/package: 31 flagged, 1 with a module `cloudflare/` package (remaining use shared challenge/legacy handling or flag needs review).
- Account code/login surface detected: 13 modules.
- Pages-tab modules: 22 — AzNude, CamCaps, CandidShiny, Coomer, Coser, CosplayPornTube, Cosplayboobs, Cosplaytele, FullVideos, HentaiMama, JavGuru, LatestLeaks, LeakGallery, PerverZija, PimpBunny, PornHub, PornOne, StrawberryFields, Sxyprn, Wumaobi, XFetish, XXXParodyHD.
- Modules with no module-specific unit tests found: 36.
- Locale parity gaps found in base strings: ja missing in 19 modules, zh-rCN missing in 19 modules (listed per module doc; pre-existing translation debt).

## Deep-audit next pass

Use the per-module checklist: start with modules whose user-visible reports or account surfaces are highest priority (login/gated modules: `XHamster`, `PornHub`, `FapFolder`, `OnAir`, `Strawberry`, `MissAV`, `HentaiMama`, `RouVideo`, `Wumaobi`, `LeakGallery`, `RedGifs`, `PimpBunny`, `PornHoarder`). For each: capture live pages, update the module doc sections with verified selectors/endpoints, fix code, add parser tests, then promote its status in the index.
