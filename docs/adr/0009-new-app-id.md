# ADR-0009: Move to the `com.revolutiontech.pelipack` app ID

## Context

The app was renamed Pelipack in 0.4.0, but only in what users see: the app ID stayed
`com.packinglist`, and so did the code's packages (product spec D-16, as decided then). The reason
was that Android treats a new app ID as a different app. It installs next to the old one with
none of its data, so changing the ID would have left users' lists behind.

0.6.0 added export and import of all data as a JSON file (product spec §4.8, ADR-0008). A user can
now carry everything across to a new app in a minute. The app is installed directly from APKs, not
from a store, so there is no listing to keep.

## Decision

From 0.7.0 the app ID is `com.revolutiontech.pelipack`, and every Kotlin package and Android namespace
moves to match. Names that mean the app become Pelipack (`PelipackApplication`, `PelipackApp`,
`PelipackTheme`, `PelipackDatabase` stored in `pelipack.db`, the convention plugin IDs, the signing
environment variables). Domain names stay: a packing list is what users make in Pelipack.

The database keeps its schema version (3) and migration history; the new app simply starts at
version 3. Releases keep the same signing key and continue the version numbers (0.7.0, versionCode 9).

## Consequences

- Users move their data once: export in the old app, import with Replace in the new one, then
  uninstall the old app. Both apps look the same in the launcher until then.
- Android Auto Backup starts over for the new app ID.
- The code reads as one product, with no history to explain in its package names.
- The app ID MUST NOT change again: after this, there is no reason left to.
