# KiduyuTV — working notes

Kotlin/Compose Android app for Android TV, Fire TV, phone and tablet.
Repo `kiduyu-klaus/KiduyuTv_final`, branch `main`.

## Workflow

1. Make the change.
2. Verify without Gradle (see below).
3. **Commit locally. Do not push.** The user says "Push" when they want it on
   `main`; only then push, then poll CI and confirm the release tag.
4. Report what changed and why.

Never run Gradle (`./gradlew`, `gradle`). The user has ruled it out: builds are
slow and CI already compiles both ABI sets.

## Verification without Gradle

- `java -jar /tmp/ktlint.jar --relative <path>` for style, unused imports and
  parse errors. Keep the touched package clean.
- Static checks in Python for what ktlint cannot see: duplicated declarations,
  brace balance, call-site argument counts, undefined constants.
- Prove backend behaviour with `curl` before blaming the app; it is usually
  faster and more honest than reading code. CDN probes need `-g` because `[`
  and `]` in these URLs are read as curl globs.

## CI

`.github/workflows` builds phone and TV ABI APKs, creates a GitHub Release and
tag, updates the changelog and deploys Pages. Version comes from `VERSION`.

## Player notes

- `ui/player/directstream/` holds the native player. `DirectStreamActivity` is
  the TV (landscape) UI, `MobileDirectStreamActivity` the phone/tablet UI,
  `PlayerEngine` the shared Media3 wrapper, `StreamResolver`/`ProvidersApi` the
  backend side.
- Provider files are often Google Drive behind a worker: `HEAD` answers `200`
  while `GET` answers `403` with `downloadQuotaExceeded`. Never trust a HEAD
  probe to decide whether a source plays.
- Stream `headers` from the backend reach Media3 through
  `PlayerEngine.buildDataSourceFactory()` → `setDefaultRequestProperties`.
- `ui/player/webview/PlayerActivity` is the legacy WebView player; it hands
  captured streams to the native player through `EXTRA_SNIFFED_*` extras.

## Phone bottom chrome

- `MobileNavGraph` owns the bottom strip: `NavHost` (`weight(1f)`), then the
  persistent `BannerAdView` host, then `MobileBottomNavigation`. The banner is
  above the tab bar on purpose. The bar is the only element that reserves the
  system navigation bar inset, so an ad placed after it is laid out into the
  gesture bar strip and gets covered.
- The bar is shown only for `MOBILE_TAB_ROUTES`; detail, search and settings
  destinations keep the banner and the banner takes `navigationBarsPadding()`
  itself there.
- The tab screens keep no `bottomBar` of their own and set
  `contentWindowInsets` to Top + Horizontal. With the bar hoisted out of them
  they would otherwise reserve the bottom inset a second time and leave a gap
  above the banner.

## Settings on phone and tablet

- `ui/screens/settings/redesign/` owns the phone/tablet settings UI:
  `SettingsFlow` (page stack + sheets + side effects), `SettingsPages` (one
  composable per page and the `SettingsPageHost`/`SettingsScreenState` handed to
  them), `SettingsComponents` (rows, cards, sheets, pickers),
  `SettingsDesign` (colours, tints, `SetIcon` vector set), `SettingsSheets`,
  `SettingsLicensesPage`, `TraktLoginScreen`, `TraktProfilePage`.
- `MobileSettingsScreen` and `MobileTraktProfileScreen` are thin wrappers so the
  navigation graph keeps its call sites. Licences opens as its own route on
  phone; the TV settings screen still uses `ui/screens/licenses/LicensesScreen`.
- `TraktAuthActivity` renders Compose on every form factor: `TraktAuthTvScreen`
  on TV, `TraktLoginScreen` (activation code + WebView) elsewhere. Both read the
  device-code flow state held by the activity.
- Pages scroll inside a `weight(1f)` column under a shared `SettingsHeader`;
  do not put `fillMaxSize()` content in that column or the page overflows.

## Release details

- `UpdateUtil.fetchLatestReleaseMetadata()` is the single source for what the
  app says about a release: title, tag, author, time, prose notes and the
  commit list parsed out of the release body. The release workflow writes one
  bullet per commit and no prose, so `notes` is usually empty and `commits`
  carries the content.
- `SplashActivity` turns that into the "update available" prompt;
  `ui/components/ReleaseDetailsDialog` shows the same details from Settings
  ("What's new" on phone, the App Version card on TV). Both read
  `SettingsViewModel.releaseMetadata`, which is refreshed on screen open and on
  demand. There is no download action in the settings dialog: the Updates
  section owns that.

## String resources

- Every user-facing string lives in `app/src/main/res/values/strings.xml`; do
  not add inline literals in Compose, dialogs, toasts or notifications.
- Keys are `<screen>_<context>` (for example `settings_screen_clear_cache`) and
  are reused when the text is identical. Runtime values become positional
  format arguments (`%1$s`, `%1$d`, and `%%` for a literal percent sign).
- Compose reads them with `stringResource(R.string.key, args)`. Activities,
  adapters, custom views and ViewModels that already hold a `Context` use
  `getString(...)` / `context.getString(...)`. Non-composable helpers that need
  text take a `Context` parameter.
- Previews, log tags, analytics keys, test tags, animation labels, URLs, emoji
  and bare numbers stay inline on purpose.
- Verify without Gradle: every `R.string.*` reference must resolve, keys must be
  unique, and the format-specifier count of each resource must match the
  arguments passed at the call site.

## Languages

- `util/AppLanguage` is the list the selector offers; `util/AppLocale` applies
  the choice. The tag is stored in `SettingsManager` under `app_language`, and
  an empty tag follows the device.
- Every activity (and `KiduyuTvApp`) overrides `attachBaseContext` and funnels
  the base context through `AppLocale.wrap`, which returns a
  `createConfigurationContext` copy carrying the chosen locale. This is what
  makes Compose's `stringResource` and the resource system agree on API 24+;
  AppCompat's per-app locales only cover AppCompat activities and the app is
  built on `ComponentActivity`.
- Picking a language calls `AppLocale.apply`, which persists the tag and
  recreates the activity. There is no in-place recomposition path.
- Translations cover the settings and navigation surface (223 keys). Complete:
  `values-es`, `values-fr`, `values-sw`, `values-hi`, `values-pt`, `values-de`,
  `values-nl`, `values-id`, `values-fil`. Partial, settings and language picker
  only: `values-ar`, `values-pl`, `values-zu` — the remaining keys fall back to
  English until someone reviews the text. Adding a language means a
  `values-<tag>/strings.xml` plus one `AppLanguage` entry; `AppLanguage.fromTag`
  falls back to `SYSTEM` for tags it does not know.
- The folder suffix must match the enum tag: `pt`, `nl`, `de`, `fil`, `pl`,
  `ar`, `zu`, `id`.
- Verify without Gradle: parse every `values-*/strings.xml`, and check that each
  translated key exists in the default file and keeps the same `%n$` specifiers.

## Mobile redesign (`moviesscreen_final1.html`)

- Design tokens, glyphs and shared chrome live in
  `ui/components/mobile/redesign/MobileDesign.kt` (colors, `MobileGlyph`,
  `MobileScreenHeader`, `MobileSearchBar`, `MobileChip`, `MobileRailHeader`,
  `MobilePosterCard`, `MobileShotTile` helpers). `MobilePlayback.kt` holds the
  play helpers used by the hero and the detail page.
- Poster placeholder stays a tinted gradient carrying the title and the rating
  pill (`posterGradient` / `shotGradient`), never a flat grey box.
- Grids are three columns everywhere, tablets included: `mobileGridColumns`
  is intentionally constant.
- Heroes sit under the status bar: the movies hero and the detail backdrop
  add `WindowInsets.statusBars` height themselves and the header is a
  transparent overlay until the list scrolls (mock-up behaviour), so
  never add `statusBarsPadding()` to the image box, only to its content.
- Search: the bar is part of the Movies / See all / Genres headers and submits
  to `Screen.MobileSearch.createRoute(query)`. The existing search screen does
  the work; only the entry point moved out of the header icon.
- Genres come from `genre/movie/list` and `genre/tv/list`; no hardcoded lists.
- Videos and poster sheets page locally (24 posters at a time) because TMDB
  returns the whole set in one response.

## Version control

- Push every change to `beta` (the prerelease channel) unless the user says
  otherwise for that specific push. `main` is the stable channel and only gets
  changes when it is named explicitly.
