# Data model

One type per sample-pack CSV (`web/src/lib/types.ts`). The columns are exactly those in `data/sample-pack/FIELDS.md`. An empty cell becomes `null`, and the app shows it as **missing**. It is never filled in.

```
Zone       zone, streets, power (on|off), off_since?, expected_back?
Household  household_id, name, kind (household|place), address, zone, people, phone, registered_at
Need       need_id, household_id, need_type, life_critical, details, active_when (now|if power goes out), reported_at
Resource   resource_id, household_id, resource_type, power_source (grid|generator|none), capacity?,
           available_until?, confirmed, confirmed_by?, confirmed_at?, notes?
```

Derived by the matcher (`web/src/lib/matcher.ts`):

```
Cite        file, id, field, value          one CSV field the result relies on
Option      resource_id, verdict (usable|lead|unclear|not_working|no_room), reasons[], cites[], coverage?
NeedResult  need_id, active, status, match?, handoff, handoff_reasons[], summary, options[], cites[]
```

## Status of a need

| Status | Meaning | Who acts |
|---|---|---|
| matched | Confirmed resource, right type, working, room | nobody (show it) |
| confirm | As above, but life-critical | coordinator confirms by phone |
| check | Capacity missing or not comparable, or possible duplicate | coordinator |
| lead | Only an unconfirmed offer exists | coordinator follows up; never promised |
| none | Nothing of that type works or has room | coordinator |
| inactive | "If power goes out", and the zone still has power | — |

## Capacity

Capacity is free text, so the matcher compares it only when both sides have the same unit and an exact number: sockets/phones, households, people, meals, litres (stock) vs litres a day, and watts plus devices. Anything else, such as "1 freezer load" vs "a full chest freezer" or "a few crates, ask first", is **unclear**, and a person decides. Phone charging assumes one phone per socket, and the app says so.

## Order

Life-critical first, then by `reported_at`. Capacity is used up in that order.
