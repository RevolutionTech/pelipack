# Google Play graphics

| File | Play Console field | Format |
|---|---|---|
| `icon-512.png` | App icon | 512 × 512, 32-bit PNG. The launcher mark inside the central 80% of a full-bleed cream square. Play adds its own rounded mask. |
| `feature-graphic.png` | Feature graphic | 1024 × 500, 24-bit PNG, no alpha. Full logo, name and tagline in navy on cream. |
| `screenshots/01-lists.png` … `04-templates.png` | Phone screenshots | 1233 × 2673 PNG, light theme. |

## Regenerating

Icon and feature graphic (needs `rsvg-convert` and macOS `sips`):

```
design/play/render.sh
```

The script reads `design/logo/mark.svg` and `design/logo/logo-light.svg`. The feature graphic text uses the system's Helvetica Neue, so a machine without it makes slightly different letters.

The icon's background has alpha 254 of 255 so the PNG stays 32-bit RGBA. The difference is not visible.

Screenshots come from the real app, run on the JVM with Robolectric and Roborazzi (`app/src/test/.../store/StoreScreenshotsTest.kt`):

```
./gradlew :app:recordRoborazziDebug --tests '*StoreScreenshots*'   # write the files
./gradlew :app:verifyRoborazziDebug                                  # check they still match the app
```

When the UI changes on purpose, record them again and look at each file before you commit.
