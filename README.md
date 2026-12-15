<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="design/logo/logo-dark.svg">
    <img src="design/logo/logo-light.svg" alt="Pelipack logo: a pelican beside a suitcase, with a paper plane flying overhead" width="200">
  </picture>
</p>

# Pelipack

An offline Android app for writing packing lists and checking items off as you
pack. It has a Google Keep-style checklist and reusable templates you can
combine when starting a new list. Everything can be exported to a JSON file
and imported again from the Settings tab.

### Moving from the old app (0.6.0 and earlier)

From 0.7.0 Pelipack has a new app ID, `com.revolutiontech.pelipack`, so Android installs it next to
the old app (`com.packinglist`) instead of updating it. To bring your lists and templates across:

1. In the old Pelipack: **Settings → Export to file**.
2. Install the new APK.
3. In the new Pelipack: **Settings → Import from file**, pick the file and choose **Replace my data**.
4. Check your lists, then uninstall the old app (Android's app info shows which is which).

- Product spec: [docs/product-spec.md](docs/product-spec.md)
- Technical spec: [docs/technical-spec.md](docs/technical-spec.md)
- Contributor and agent guide: [AGENTS.md](AGENTS.md)

## Quick start

```
./gradlew assembleDebug                                       # build
./gradlew ktlintFormat detekt lint test verifyRoborazziDebug  # check before committing
```

Requires the latest stable Android Studio and JDK 21 (the app targets JVM 17).

## Release builds

`./gradlew assembleRelease` signs the APK with the key named in a `keystore.properties` file at the
repository root (gitignored, never commit it or the keystore):

```
storeFile=/absolute/path/to/pelipack.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

Or set the environment variables `PELIPACK_KEYSTORE`, `PELIPACK_KEYSTORE_PASSWORD`,
`PELIPACK_KEY_ALIAS` and `PELIPACK_KEY_PASSWORD` instead. Always sign with the same key and raise
`versionCode`: an APK signed with another key cannot update the installed app, and uninstalling it
deletes the user's lists.

The release key's certificate SHA-256 is
`68832b227d420b6f91256e6feeaa1e198d2fd20686de26d110231adcf080cafa` (ADR-0010). Check an APK with:

```
apksigner verify --print-certs pelipack-X.Y.Z.apk
```

### Publishing a release

Pushing a version tag builds the signed APK on GitHub and attaches it to that tag's
[GitHub Release](https://github.com/RevolutionTech/pelipack/releases):

```
git tag -a v1.2.3 -m "Pelipack 1.2.3"   # must match versionName
git push origin v1.2.3
```

For a tag made before the workflow existed, use **Actions → Release → Run workflow** and enter the
tag. The workflow needs these repository secrets (**Settings → Secrets and variables → Actions**):

| Secret | Value |
|---|---|
| `PELIPACK_KEYSTORE_BASE64` | The keystore file, base64-encoded: `base64 -w0 pelipack.keystore` (on macOS: `base64 -i pelipack.keystore`) |
| `PELIPACK_KEYSTORE_PASSWORD` | The keystore password |
| `PELIPACK_KEY_ALIAS` | The key alias |
| `PELIPACK_KEY_PASSWORD` | The key password |
