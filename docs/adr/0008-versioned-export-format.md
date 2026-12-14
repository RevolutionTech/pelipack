# ADR-0008: A versioned export file format, separate from the database schema

## Context

Users can export all their data to a JSON file and import it again (product spec §4.8), possibly
into a different, later version of the app, and possibly after editing it by hand. The simplest
format would be a dump of the Room tables. But the database changes with features (it is on
version 3), uses internal IDs, epoch numbers and stored codes, and a file written today must still
import years from now.

## Decision

The file has its own format, identified by `"format": "pelipack"` and an integer `formatVersion`
(technical spec §6.6). It is described by `@Serializable` classes in `core:data/transfer` that are
separate from the Room entities and the domain models; one mapper converts between them. There are
no database IDs; order is array order; dates are ISO 8601 text; defaults are left out.

`formatVersion` is bumped only when an older app could not read the file safely. Adding an optional
field doesn't bump it, because readers ignore unknown fields. Each version has a golden file in the
tests that must keep decoding unchanged.

Import is strict about structure and lenient about values: a missing name or item list refuses the
file, but a value the app can't use is fixed the way the app already reads its own database.

## Consequences

- A schema change needs the mapper updated, not the file format, and old files keep importing.
- A file is readable and editable by people, and other tools could produce it.
- A newer app's file with a higher version is refused with a clear message rather than misread.
- There is one more model to keep in step with the database; the round-trip test (export, Replace
  import, export again, compare) catches a field that was forgotten.
