#!/usr/bin/env bash
# Regenerates the Google Play graphics from design/logo/*.svg. Needs rsvg-convert and macOS sips.
# Run from anywhere:  design/play/render.sh
# The phone screenshots are not made here: `./gradlew :app:recordRoborazziDebug` writes them.
set -euo pipefail

here="$(cd "$(dirname "$0")" && pwd)"
logo="$here/../logo"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

navy="#142840"
cream="#F8F4EB"

# Inner drawing of an SVG: everything between the root tags, minus the mark's own background rectangle.
inner() { sed -e '1d;$d' "$1" | grep -v '<rect width="512" height="512"'; }

# App icon: the launcher mark on a full-bleed cream square, inside the central 80%. Play adds its own mask.
{
  echo '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">'
  # fill-opacity 0.996 (alpha 254 of 255) keeps the PNG 32-bit RGBA, which Play asks for; it is invisible.
  echo "<rect width=\"512\" height=\"512\" fill=\"$cream\" fill-opacity=\"0.996\"/>"
  echo '<g transform="translate(51.2 51.2) scale(0.8)">'
  inner "$logo/mark.svg"
  echo '</g></svg>'
} > "$work/icon.svg"
rsvg-convert -w 512 -h 512 "$work/icon.svg" -o "$here/icon-512.png"

# Feature graphic: 1024 x 500, no alpha channel. The full logo, the name and a tagline, all in navy on cream.
# The logo's viewBox is 386.659 x 486.451; it is drawn 400 high, so 318 wide.
{
  echo '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 500">'
  echo "<rect width=\"1024\" height=\"500\" fill=\"$cream\"/>"
  echo '<g transform="translate(90 50) scale(0.8223)">'
  inner "$logo/logo-light.svg"
  echo '</g>'
  echo "<text x=\"470\" y=\"236\" font-family=\"Helvetica Neue, Helvetica, Arial, sans-serif\" font-size=\"112\" font-weight=\"700\" fill=\"$navy\">Pelipack</text>"
  echo "<text x=\"474\" y=\"300\" font-family=\"Helvetica Neue, Helvetica, Arial, sans-serif\" font-size=\"38\" fill=\"$navy\">Packing lists from</text>"
  echo "<text x=\"474\" y=\"346\" font-family=\"Helvetica Neue, Helvetica, Arial, sans-serif\" font-size=\"38\" fill=\"$navy\">reusable templates</text>"
  echo '</svg>'
} > "$work/feature.svg"
rsvg-convert -w 1024 -h 500 "$work/feature.svg" -o "$work/feature-alpha.png"
# A round trip through JPEG (quality 100) drops the alpha channel; the background is opaque cream anyway.
sips -s format jpeg -s formatOptions 100 "$work/feature-alpha.png" --out "$work/feature.jpg" >/dev/null
sips -s format png "$work/feature.jpg" --out "$here/feature-graphic.png" >/dev/null
