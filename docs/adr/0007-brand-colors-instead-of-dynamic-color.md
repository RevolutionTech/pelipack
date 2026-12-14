# ADR-0007: Brand colors instead of dynamic color

## Context

The app is now Pelipack, with a navy, coral and cream logo (product spec §7.2). Until 0.3.0 it used
Material You dynamic color on Android 12+ (colors taken from the wallpaper) and a teal fallback
palette on older phones, so on most phones it looked nothing like its logo.

## Decision

Use one brand color scheme on every Android version, in light and dark theme. The schemes are
generated from the brand colors with Material Color Utilities (`design/colors`), with a few roles
pinned to the exact brand colors: navy primary, cream surfaces and a coral accent container. The
generated tokens are committed as Kotlin; dynamic color is removed from `PelipackTheme` (then `PackingListTheme`).

## Consequences

- The app looks the same on every phone and matches its launcher icon and splash screen.
- It no longer follows the wallpaper. A setting for dynamic color can be added later; the theme would
  then pick the dynamic scheme when it is on.
- Changing a brand color means re-running the generator and re-recording screenshots.
  `ColorContrastTest` guards the contrast of every text and icon pair.
