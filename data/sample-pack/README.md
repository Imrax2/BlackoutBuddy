# BlackoutBuddy sample pack

Fake but realistic data for BlackoutBuddy. Your product can run on it from the first minute. Every person, street and offer in it is made up.

## The domain

Linden Hill is a neighbourhood in the municipality of Westmere. It has four zones, one per street. A substation fault cut the power to Birch Lane (zone A) this morning. The other three zones still have power.

Residents register in the app before anything goes wrong. They list what they would need in a power cut and what they can offer: a generator, bottled water, a fridge, a warm room. Eva Moreau is the volunteer block coordinator. She phones people to confirm offers.

### Who uses it

- **Block coordinator:** sees every need and every offer, and decides who gets what.
- **Residents:** register needs and offers, and see what they've been matched to.
- **Municipality:** pays for the product and watches the whole neighbourhood during an outage.

### The rules that matter

- Life-critical needs come first. A person confirms every life-critical match before anyone relies on it.
- A match needs a confirmed resource of the right type that is working and has room for the need.
- A resource on grid power works only while its zone has power.
- A generator works until its `available_until` time.
- An offer that isn't confirmed can be shown as a lead. It is never promised.
- A need marked `if power goes out` becomes active when its zone loses power.
- Water needs are per day. Water offers are a total stock.
- Now is 18 December 2026, 09:30.

## A typical day

It's 09:30. Birch Lane has been dark since 06:40. The power company says it will be back at 18:00.

Eva has her phone, a list and a lot of messages. Mira Holt's insulin has been out of the fridge for three hours. Rosa Ferreira's oxygen machine runs on her neighbour's generator through a cable on the landing. People want to know where to charge their phones and who has water.

Eva needs one view: every active need, the resource it's matched to, and why. When she promises something to a neighbour, it has to be there when they knock.

## Files

| File | What it holds |
|---|---|
| `zones.csv` | The four zones and whether each one has power right now |
| `households.csv` | Every registered household and place, with its address and zone |
| `needs.csv` | What each household needs, and whether it's needed now or only in a power cut |
| `resources.csv` | What each household or place offers, and whether the coordinator confirmed it |

Every column is described in `FIELDS.md`.
