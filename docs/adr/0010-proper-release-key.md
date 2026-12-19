# ADR-0010: Sign releases with a proper release key

Status: Superseded by [ADR-0011](0011-play-app-signing.md) for releases from 0.8.0.

## Context

The 0.7.0 and 0.7.1 test builds were signed with an Android debug keystore (alias
`androiddebugkey`, certificate `CN=Android Debug`, SHA-256
`f5c5dee1943f985355b8ed5f4983a88997e1b7a6e29ccbd20ed82339ffdba5d6`). Every debug keystore uses
the same well-known password, and Google Play refuses debug certificates.

Android lets an update install only if it is signed with the same key as the installed app.
The only alternative is to uninstall the app, which deletes the user's data. So the key must be
right before anyone depends on it. No release had been published yet, and the only install was a
test phone, which can move its data across with export and import (ADR-0008).

## Decision

Replace the debug key outright, without key rotation, before the first published release. Releases
are signed with a dedicated release key: a PKCS12 keystore, alias `pelipack`, RSA 4096,
certificate `CN=Pelipack, O=RevolutionTech`, valid for 10,000 days. Its certificate SHA-256 is:

`68832b227d420b6f91256e6feeaa1e198d2fd20686de26d110231adcf080cafa`

This replaces the "same signing key" line of ADR-0009 for 0.7.0 and later. The published 0.7.0
and 0.7.1 APKs are rebuilt from their tags and signed with this key.

## Consequences

- The release key MUST NOT change from now on. Every update must be signed with it; the only
  alternative is uninstalling, which deletes the user's data.
- The release workflow enforces this: it refuses an APK whose certificate is not `CERT_SHA256` in
  `.github/workflows/release.yml`.
- Anyone can check an APK with `apksigner verify --print-certs`.
- The keystore and its password are kept outside the repository and backed up by the maintainer.
  If they are lost, no future update can install over the app.
- The test install signed with the debug key must be reinstalled once: export, uninstall, install,
  then import with "Replace my data".
