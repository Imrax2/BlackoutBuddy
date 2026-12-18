# Field dictionary

All files are UTF-8 CSV with a header row. Times are local, `YYYY-MM-DD HH:MM`.

## zones.csv

| Column | Type | Meaning |
|---|---|---|
| `zone` | text | Zone letter, `A` to `D` |
| `streets` | text | The street the zone covers |
| `power` | text | `on` or `off` right now |
| `off_since` | datetime | When the power went off. Blank when the power is on |
| `expected_back` | datetime | When the power company expects it back. Blank when the power is on |

## households.csv

| Column | Type | Meaning |
|---|---|---|
| `household_id` | text | Unique ID, for example `H-101` |
| `name` | text | The contact person, or the name of the place |
| `kind` | text | `household` or `place` |
| `address` | text | Street address, with the flat number if there is one |
| `zone` | text | The zone the address is in |
| `people` | number | People living there. `0` for a place |
| `phone` | text | Contact number |
| `registered_at` | datetime | When the household registered |

## needs.csv

| Column | Type | Meaning |
|---|---|---|
| `need_id` | text | Unique ID, for example `N-01` |
| `household_id` | text | Who needs it |
| `need_type` | text | One of the resource types listed below |
| `life_critical` | text | `yes` or `no` |
| `details` | text | What exactly is needed, in the resident's words |
| `active_when` | text | `now`, or `if power goes out` for a need registered in advance |
| `reported_at` | datetime | When the need was reported |

## resources.csv

| Column | Type | Meaning |
|---|---|---|
| `resource_id` | text | Unique ID, for example `R-01` |
| `household_id` | text | Who offers it |
| `resource_type` | text | One of the resource types listed below |
| `power_source` | text | `grid`, `generator` or `none` |
| `capacity` | text | How much it can cover, as the owner entered it |
| `available_until` | datetime | When it stops, for example when a generator runs out of fuel. Blank when there is no end time |
| `confirmed` | text | `yes` when the coordinator confirmed it by phone, `no` when not |
| `confirmed_by` | text | Who confirmed it |
| `confirmed_at` | datetime | When it was confirmed |
| `notes` | text | Free text from the owner |

## Resource types

`medicine cooling`, `power for a medical device`, `food cooling`, `phone charging`, `drinking water`, `warm room`, `hot meals`.
