# Pelipack logo

| File | What it is |
|---|---|
| `logo.jpg` | The original logo (1024 × 1024 raster). The source of everything else here. |
| `logo.svg` | Full logo traced to vectors: pelican, suitcase, paper plane and its dashed path. |
| `logo-light.svg`, `logo-dark.svg` | The full logo without a background, for the repository README: navy ink for light pages, cream ink for dark ones. |
| `mark.svg` | The launcher mark: pelican and suitcase only. The plane and dashes turn to noise at icon size. |
| `trace.py` | Traces `logo.jpg` and writes the SVGs above and the Android drawables below. |

Generated Android files (do not edit them by hand; change `trace.py` and run it again):

- `app/src/main/res/drawable/ic_launcher_foreground.xml`: adaptive icon foreground, inside the 66 dp safe circle.
- `app/src/main/res/drawable/ic_launcher_monochrome.xml`: themed icon (Android 13+), the mark's silhouette.
- `app/src/main/res/drawable/splash_icon.xml`: splash screen icon, inside the 192 dp circle.
- `core/designsystem/src/main/res/drawable/logo.xml`: the full logo for in-app use.

The splash icon and in-app logo use the colors `@color/logo_ink` and `@color/logo_accent`, so dark
theme can lighten the navy.

## Regenerating

From the repository root:

```
pip install potracer pillow numpy
python3 -I design/logo/trace.py
```

The script scales the image up 2×, separates coral (red well above blue) from navy (dark), and
traces each color with potrace. Holes such as the eye and the suitcase handle are separate curves,
filled even-odd.

## Colors

| Name | Hex | Use |
|---|---|---|
| Navy | `#142840` | Pelican, suitcase; the app's primary color |
| Coral | `#FC6B5A` | Beak, plane, suitcase stripe; the app's accent |
| Cream | `#F8F4EB` | Background; the app's light surfaces |
