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
2. Install Pelipack from Google Play.
3. In the new Pelipack: **Settings → Import from file**, pick the file and choose **Replace my data**.
4. Check your lists, then uninstall the old app (Android's app info shows which is which).

If you tested the 0.7.x APKs from GitHub: export in that app (**Settings → Export to file**), uninstall it, install Pelipack from Google Play, then **Settings → Import from file → Replace my data**. Google Play signs the app with a different key, so Android cannot update the APK in place (ADR-0011).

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

`./gradlew bundleRelease` builds the app bundle (`.aab`) for Google Play. It signs the bundle with the
*upload key*, named in a `keystore.properties` file at the repository root (gitignored, never commit it
or the keystore):

```
storeFile=/absolute/path/to/pelipack-upload.p12
storePassword=...
keyAlias=...
keyPassword=...
```

Or set the environment variables `PELIPACK_KEYSTORE`, `PELIPACK_KEYSTORE_PASSWORD`,
`PELIPACK_KEY_ALIAS` and `PELIPACK_KEY_PASSWORD` instead. Without a key the bundle is unsigned.

Google Play re-signs the app with its own app signing key. The upload key only proves that an upload
comes from us, and it can be reset in Play Console (ADR-0011). The upload key's certificate SHA-256 is
`ece81e35a03f318e885869b9ed111b6b68ef9dfe1ce20b2c7c2f2af801ebbbd7`. Check a bundle with:

```
keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab
```

Google holds the app signing key. Play Console shows two certificates for it, with these SHA-256
values:

- Classical: `69235836e1a929e95790fcdd4e7851c329743853bcc6e1a8c17576fe505dd50a`
- Post-quantum: `08007bf1e49f896cd0a5842f9aa77c5a176d23eac31e06a16633e328d01cfdb2`

### Publishing a release

Pushing a version tag builds the signed bundle on GitHub, creates the tag's
[GitHub Release](https://github.com/RevolutionTech/pelipack/releases) with the CHANGELOG notes (no
files attached), and uploads the bundle to the **internal testing** track of Google Play:

```
git tag -a v1.2.3 -m "Pelipack 1.2.3"   # must match versionName
git push origin v1.2.3
```

Then promote the release by hand in Play Console: internal → closed test → production. The Play
release notes are the version's CHANGELOG section, and must fit 500 characters.

The first bundle (0.8.0) is uploaded by hand in Play Console, because the Play Developer API accepts
uploads only after one upload was made there. For a tag that has no run yet, use
**Actions → Release → Run workflow** and enter the tag. The workflow needs these repository secrets and
variable (**Settings → Secrets and variables → Actions**):

| Name | Value |
|---|---|
| Secret `PELIPACK_KEYSTORE_BASE64` | The upload keystore file, base64-encoded: `base64 -w0 pelipack-upload.p12` (on macOS: `base64 -i pelipack-upload.p12`) |
| Secret `PELIPACK_KEYSTORE_PASSWORD` | The upload keystore password |
| Secret `PELIPACK_KEY_ALIAS` | The upload key alias (`pelipack-upload`) |
| Secret `PELIPACK_KEY_PASSWORD` | The upload key password |
| Secret `GCP_WORKLOAD_IDENTITY_PROVIDER` | The full name of the Workload Identity provider, `projects/…/locations/global/workloadIdentityPools/…/providers/…` |
| Secret `GCP_SERVICE_ACCOUNT` | The email of the service account that Play Console lets release apps |
| Variable `PLAY_RELEASE_STATUS` (optional) | `draft` while the Play app is still a draft. Leave it unset for `completed`. |
