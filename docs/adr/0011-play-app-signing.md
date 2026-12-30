# ADR-0011: Publish on Google Play with Play App Signing

## Context

Pelipack goes to Google Play. Play re-signs every app with an *app signing key*. The developer
signs uploads with a separate *upload key*. There are two ways to get the app signing key:

- Upload our own key. One key then signs the app on GitHub and on Play. We keep a copy of it, so
  we can lose it, and so can anyone who steals the copy.
- Let Google generate it. Google holds the only copy. New apps get quantum-ready hybrid signing
  (classical RSA 4096 plus ML-DSA-65, and a classical key for Android 16 and lower).

The release key of ADR-0010 has only one install: the maintainer's phone. The maintainer is the
only user, and Export and Import (ADR-0008) moves the data to a new install. So a new signing key
costs almost nothing now.

The developer account is a personal account. Play requires a closed test (12 testers for 14
consecutive days) only for personal accounts created after 13 November 2023. This account is older,
and Play Console shows no such requirement for the app.

## Decision

- Use Play App Signing with a Google-generated app signing key. Do not upload the old release
  key. The app ID `com.revolutiontech.pelipack` does not change (ADR-0009).
- Sign uploads with a separate upload key: PKCS12, alias `pelipack-upload`, RSA 4096,
  `CN=Pelipack Upload, O=RevolutionTech`, valid for 10,000 days. Its certificate SHA-256 is:

  `ece81e35a03f318e885869b9ed111b6b68ef9dfe1ce20b2c7c2f2af801ebbbd7`

- GitHub Releases carry no APK. A tag gets a GitHub Release with the CHANGELOG notes only. Users
  install from Google Play.
- Pushing a tag `vX.Y.Z` builds the signed bundle and uploads it to Play's internal testing
  track. The workflow authenticates to Google with Workload Identity Federation, so no Google key
  is stored in GitHub.
- The maintainer promotes a release to production by hand in Play Console.
- The first bundle (0.8.0) is uploaded by hand, because the Play Developer API accepts uploads
  only after one upload was made through Play Console.

## Consequences

- The old release key (ADR-0010, certificate `68832b22…cafa`) is retired. The maintainer keeps
  it backed up. No new build uses it.
- The 0.7.x test install must be reinstalled: export, uninstall, install from Google Play, then
  import with Replace. Android cannot update an app that a different key signed.
- If the upload key is lost or leaks, the maintainer resets it in Play Console. Users are not
  affected. The release workflow checks `UPLOAD_CERT_SHA256` and must change with the new key.
- Only Google holds the app signing key. Nobody can sign an update for the installed app
  outside Play.
- Google created the Play app signing certificates, so they were known only after the app was set
  up in Play Console. The README records them.
- Play registers the app for Android developer verification automatically.
- There is no sideload channel any more. Testers need Play, through the testing tracks.
- The first upload is manual. Later uploads need the repository secrets and the Play service
  account described in the README.
