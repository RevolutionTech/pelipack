# Plan: Pelipack name, logo and brand colors

Status: **proposal, not started.** Once the decisions in §2 are settled, the requirements in §3 go
into `product-spec.md`, the design in §4 into `technical-spec.md` (with an ADR for D3), and this
file is deleted.

## 1. Goal

Rename the app **Pelipack**, and give it the pelican logo (a navy pelican with a coral beak, a coral-and-navy suitcase and a
coral paper plane on a dashed path, on cream) and a color scheme that matches it.

- The logo becomes the **launcher icon**, the **splash screen** and the picture on the **empty
  Lists screen**.
- The app's colors come from the logo: **navy**, **coral** and **cream**.
- Everywhere users see the app's name, it is **Pelipack**.

Colors sampled from the logo:

| Name | Hex | Where in the logo |
|---|---|---|
| Navy | `#142840` | Pelican, suitcase body, dashes |
| Coral | `#FC6B5A` | Beak, plane, suitcase stripe |
| Cream | `#F8F4EB` | Background |

Contrast (WCAG): navy on cream 13.2:1 (fine for any text), coral on cream 2.7:1 and white on coral
2.9:1 (**too low for text**), navy on coral 5.0:1 (fine for text). This drives D4.

## 2. Decisions to confirm

Each has a recommendation, which the rest of this plan assumes.

| # | Question | Recommendation |
|---|---|---|
| D1 | The logo is a 1024 px JPEG with a cream background. What do we build the icon from? | **Redraw it as vectors** (SVG, then Android VectorDrawable): trace the navy and coral shapes separately, then clean up by hand. A raster cut-out would blur at some sizes and can't make the monochrome icon (D2). The traced SVG goes to you for review before anything else. |
| D2 | The full logo is tall, with thin dashes and a small plane. At launcher size (about 48 dp, clipped to a circle or squircle) those details turn to noise. What goes in the launcher icon? | **A simplified mark**: the pelican and the suitcase, larger, on a cream background, without the dashes and plane. The **full logo** is used where there is room: the empty Lists screen (and the splash screen, if it fits the splash's circle; otherwise the mark). The **themed (monochrome) icon** on Android 13+ is the mark's silhouette in one color. |
| D3 | Today the app uses **dynamic color** (colors from the wallpaper) on Android 12+, and its own teal palette only on older phones. Keep that? | **No: use the brand colors on every phone**, so the app matches its logo. Dynamic color is removed (no setting for it now; one can be added later if wanted). |
| D4 | Which brand color leads? | **Navy is the primary color** (the New list and New template buttons, checked checkboxes, progress bars, cursors): it has strong contrast on cream. **Coral is the accent (tertiary)**, used for warm highlights: the **Packed** mark on cards, the "To do" heading and the quantity chip's fill. Text on coral is always navy, never white. |
| D5 | Background? | **Cream surfaces** (`#F8F4EB` family) instead of the current near-white, so the app feels like the logo. Cards and sheets use slightly lighter or darker cream tones from the same palette. |
| D6 | Dark theme? | Kept, following the system setting as today. Surfaces are **deep navy** (from the navy palette, not pure black); primary becomes a **light blue-navy** tone, accent a **light coral**. All text pairs meet 4.5:1. |
| D7 | What does "renamed to Pelipack" change? | **Everything the user sees**: the name under the launcher icon, the recent-apps entry, the README and the docs. **Not the app ID** (`com.packinglist`): Android treats a new app ID as a different app, so your phone would install Pelipack *next to* the old app and your lists would stay behind in the old one. The Kotlin packages and module names stay too; renaming them is churn with no visible effect. |
| D8 | Does "Packing lists" on the main screen become "Pelipack"? | **No.** The screen title says what's on the screen (your packing lists), like "Templates" and "Archive"; the app name is already under the icon. |
| D9 | A wordmark ("Pelipack" in a set typeface next to the logo)? | **Not now.** The logo has no lettering, and the app shows its name only in system places that use the system font. It can come later with a store listing. |

## 3. Product requirements (draft for a new product spec §7.x, look and feel)

| ID | Requirement |
|---|---|
| B-0 | The app is called **Pelipack**: the launcher label, the recent-apps entry and the system's app info show that name (D7). Upgrading from an earlier version keeps every list and template. |
| B-1 | The launcher icon is the pelican mark (D2) as an adaptive icon, with a themed (monochrome) layer for Android 13+. It stays recognizable in every launcher shape (circle, squircle, rounded square). |
| B-2 | Launching the app shows a splash screen with the logo mark on cream (light) or deep navy (dark), on every supported Android version (8.0+). No white flash before the first screen. |
| B-3 | The empty Lists screen (L-9) shows the full logo above "No packing lists yet". TalkBack ignores the picture (it is decoration); the text already says what to do. |
| B-4 | The app uses the brand color scheme (D3 – D6) in light and dark theme on every Android version. |
| B-5 | Every text and icon color pair meets WCAG AA: 4.5:1 for text, 3:1 for icons and large text. Coral is never used for text on cream or for text on white. |
| B-6 | The system bars (status, navigation) blend with the cream or deep-navy background, with icons that stay readable. |

## 4. Technical design

### 4.0 Name (`app`, docs)

- `app_name` becomes "Pelipack". `applicationId`, `namespace`, packages and Gradle module names
  are unchanged (D7); the technical spec says why, so nobody "fixes" it later.
- `rootProject.name` becomes `pelipack` (only build output names change, e.g. the APK file name
  `pelipack-0.x.y.apk`).
- README title and the specs' titles and summaries say Pelipack.

### 4.1 Source files

- New folder `design/logo/`: the original `logo.jpg`, the traced `logo.svg` (full logo) and
  `mark.svg` (launcher mark), and a `README.md` that says how the Android files were made from them.
- Tracing: quantize the JPEG to navy / coral / cream, trace each color layer with `potrace`, and
  combine into one SVG. Clean-up by hand: straight suitcase edges, round wheels, even dash spacing.
- SVG → VectorDrawable with Android Studio's converter rules (a small script in `design/logo/`, so
  the step can be repeated). Paths are simplified to stay under lint's VectorPath complexity limit.

### 4.2 Launcher icon (`app`)

- `mipmap-anydpi/ic_launcher.xml` (exists): adaptive icon with
  - `background`: a cream color resource,
  - `foreground`: `drawable/ic_launcher_foreground.xml`, the mark inside the 72 dp safe zone of
    the 108 dp canvas (66 dp circle for the essential shapes),
  - `monochrome`: `drawable/ic_launcher_monochrome.xml`, the mark's silhouette.
- The manifest already uses `ic_launcher` for both `icon` and `roundIcon`. minSdk is 26, so no PNG
  fallbacks are needed.

### 4.3 Splash screen (`app`)

- Add `androidx.core:core-splashscreen` (version catalog). It gives the Android 12 splash on
  Android 8 – 11 too.
- `Theme.PackingList.Starting` (parent `Theme.SplashScreen`): `windowSplashScreenBackground` cream /
  deep navy (`values-night`), `windowSplashScreenAnimatedIcon` the mark, `postSplashScreenTheme`
  `Theme.PackingList`. `MainActivity` calls `installSplashScreen()` before `super.onCreate`.
- `Theme.PackingList` (the pre-Compose window theme) gets the cream / navy `windowBackground`, so
  there is no white flash (B-2).

### 4.4 Color scheme (`core:designsystem`)

- Generate the full Material 3 light and dark schemes once with Material Color Utilities (the
  `@material/material-color-utilities` npm package, run by a script in `design/colors/`): source
  colors navy (primary), coral (tertiary), cream-tinted neutral. Then adjust by hand where the
  generated tones drift from the logo, e.g. light `primary` exactly `#142840` and light
  `surface` exactly `#F8F4EB`.
- `Color.kt`: replace the teal and sand tokens with `Navy*`, `Coral*` and `Cream*` tones; keep
  them `internal`.
- `Theme.kt`: remove the `dynamicColor` parameter and the dynamic branch (D3).
- Map coral to the places in D4 through the scheme (`tertiary`, `tertiaryContainer`), not
  hard-coded colors, so dark theme follows.
- Edge-to-edge is already on; set the system bar icon colors from the theme's light/dark choice (B-6).

### 4.5 Logo in the app (`core:designsystem`, `feature:lists`)

- `core:designsystem` gets `drawable/logo.xml` (the full logo, no background) and a
  `PackingListLogo(modifier)` composable with no content description (B-3).
- `ListsScreen`'s empty state shows it at about 160 dp above the existing text.

## 5. Delivery steps

Each step is one commit, and CI stays green after each.

1. **Name:** Pelipack (B-0). Small and independent, so it can ship first if you like.
2. **Artwork:** `design/logo/` with the traced SVGs. *Sent to you for review before step 3.*
3. **Launcher icon and splash screen** (B-1, B-2).
4. **Color scheme** (B-4 – B-6) with the contrast test; screenshots re-recorded.
5. **Logo on the empty Lists screen** (B-3).
6. **Docs and release:** product spec §7, technical spec, ADR-0007 "Brand colors instead of dynamic
   color", CHANGELOG, version bump, signed APK installed over 0.2.0 to confirm lists survive.

## 6. Testing

- **Contrast unit test** (JVM, `core:designsystem`): for light and dark schemes, every on-color /
  color pair (`onPrimary`/`primary`, `onSurface`/`surface`, `onTertiaryContainer`/
  `tertiaryContainer`, …) is at least 4.5:1; icon pairs at least 3:1 (B-5).
- **Roborazzi**: every existing screenshot changes and is re-recorded in step 3; I'll send a
  before/after sheet of the main screens in light and dark. New screenshots: empty Lists screen
  with the logo, and the launcher foreground and monochrome layers rendered in circle and
  squircle masks.
- **Lint**: VectorPath complexity, missing monochrome layer, and contrast checks (warnings are
  errors).
- **E2E**: the existing suite runs unchanged (it doesn't depend on colors); one check that the
  empty Lists screen still shows its text.
- **Upgrade check** (B-0): the release APK installs over the current one (same app ID and
  signing key) and the lists are still there; the launcher shows "Pelipack".
- **Manual** on your phone: icon on the home screen with and without themed icons, splash in light
  and dark.

## 7. Risks

- **Tracing quality**: an automatic trace of a JPEG has wobbly edges. Mitigated by the hand
  clean-up and your review of step 1. If you have the logo as a vector (SVG, AI, PDF) or a larger
  PNG, send it and the tracing step goes away.
- **Coral contrast**: coral is too light for text on cream and too dark for white text. D4 keeps
  it to fills and icons, and the contrast test fails the build if a text pair slips.
- **Losing dynamic color** is a visible change for anyone who liked wallpaper colors. Noted in the
  CHANGELOG; a setting can bring it back later.
- **Splash icon size**: the Android 12 splash crops the icon to a circle. The mark is designed for
  that (D2); the full logo is not used there unless it fits.

## 8. Out of scope

- A wordmark (D9).
- Changing the app ID or the code's package names (D7).
- A settings screen (dynamic color, theme choice).
- Store listing graphics (the app isn't published to a store).
- Animated splash icon.
