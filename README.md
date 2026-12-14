# Pelipack

An offline Android app for writing packing lists and checking items off as you
pack. It has a Google Keep-style checklist and reusable templates you can
combine when starting a new list. Everything can be exported to a JSON file
and imported again from the Settings tab.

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
storeFile=/absolute/path/to/packing-list.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

CI can set `PACKINGLIST_KEYSTORE`, `PACKINGLIST_KEYSTORE_PASSWORD`, `PACKINGLIST_KEY_ALIAS` and
`PACKINGLIST_KEY_PASSWORD` instead. Always sign with the same key and raise `versionCode`: an APK signed
with another key cannot update the installed app, and uninstalling it deletes the user's lists.
