# ADR-0005: Quantity rules are resolved when a list is created

## Context

Template items can have a quantity rule: a fixed number, or 1 per day up to a maximum (product
spec §4.6). Lists can have trip dates. A list could either store the rule and work out the number
whenever it is shown, or store only the number worked out when the list is created.

Lists from templates are already copies (ADR-0002, T-6). Users also need to change a list's
quantities by hand, and its dates, without one undoing the other.

## Decision

`CreateListFromTemplatesUseCase` resolves every rule for the trip's day count when the list is
created. List items store a plain `quantity` number; lists store their dates only for display.
Changing a list's dates never changes its items (Q-9a).

## Consequences

- A list never changes because its template or its dates changed; what the user sees is what is
  stored, and editing a quantity is a simple write.
- Recalculating quantities after a date change would need the rules again; that is ruled out by
  the product spec rather than deferred.
- Save as template turns a list's numbers into fixed rules (Q-10), since the list no longer knows
  which ones were per day.
