# ADR-0006: Item type is a column, with to-dos first in the one global order

## Context

Items can be packing items or to-dos (product spec §4.7), and to-dos always come first, in lists and
in templates. Lists already keep one dense global order over checked and unchecked items (ADR-0001).
To-dos could live in separate tables with their own order, or in the same item tables with a type.

## Decision

`list_item` and `template_item` get a `type` column (`'PACK'` or `'TODO'`, default `'PACK'`). The
global order stays single: `ItemOrdering` keeps every to-do before every packing item, and moves and
inserts stay within the item's type. Changing type moves the item across the boundary in the same
transaction. The editor shows the two types as sections of that one order.

## Consequences

- Checking, undo, delete and restore, duplicate and Save as template keep working with one code
  path; each only needs to carry the type along.
- Every ordering function must keep the invariant; a unit test runs every operation and checks it.
- Drag can't change type: the editor only reorders within a section, so type changes are explicit
  and undoable.
- Adding a third type later means extending the enum and the partition, not a new table.
