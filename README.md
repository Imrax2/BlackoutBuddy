# BlackoutBuddy

Neighbours organise during a power cut or heatwave. BlackoutBuddy shows who has a generator or water, who needs a fridge for insulin, and where people can charge their phones. The municipality or a building cooperative pays for it.

Burch SaaS Hackathon, Card 5. Runs on the official sample pack: **Linden Hill, Westmere**, 18 December 2026, 09:30. Birch Lane (zone A) has been without power since 06:40.

## What's in the repo

| Path | What |
|---|---|
| `web/` | Next.js web app: street map, the coordinator's needs view, offers, households, AI explanation |
| `data/sample-pack/` | The sample pack, unchanged (CSV, README, FIELDS) |
| `web/public/data/` | A copy of the 4 CSVs the app loads |
| `docs/DATA_MODEL.md` | Data model and matching rules |
| `docs/TEST_RESULTS.md` | Results from our own testing |
| `WEB_LOG.md` | Every decision and every AI-tool use |

## Run it

```bash
cd web
npm install
npm run dev
```

Open http://localhost:3000.

Tests (22 cases, all against the real sample pack):

```bash
cd web && npm test
```

To turn on the "Explain this match" button, copy `web/.env.example` to `web/.env.local` and add an OpenRouter key. Without it, the app still works: the rule result is the answer.

## How to read the map

The map is real OpenStreetMap data for **Fall Creek, Ithaca, New York**. Linden Hill is fictional, so for the demo its four streets are drawn on four real streets that meet there, and each sample address sits on a real building along its street in house-number order (`scripts/place_on_osm.py`, output in `web/public/data/placement.json`). The CSVs are unchanged: the app, the matcher and the AI still cite the sample-pack addresses. Map data © OpenStreetMap contributors (ODbL).

| Sample street | Drawn on (real street) |
|---|---|
| Birch Lane (zone A) | West Lincoln Street |
| Mill Street (zone B) | Auburn Street |
| Orchard Row (zone C) | Short Street |
| Harbour Road (zone D) | West Falls Street |

- **The mark on a house is its status:** red = life-critical need, black = needs help now, blue = confirmed offer, blue dashed outline = offer not confirmed (a lead, never promised), grey outline = needs help only if the power goes.
- **The grey icon inside says what:** syringe = medicine cooling, heart = medical device power, fridge = food cooling, phone = charging, drop = water, flame = warm room, bowl = hot meals.
- **A black street has no power.**
- A small number on a mark = more than one household in that building.
- A star on a mark = someone you marked as trusted in the **People** tab. Trust is your own note, saved in this browser; it never changes a match.
- **2D / 3D** switch (top right of the map): 3D raises the real building outlines to their height. Heights come from OSM where tagged (29 of 449 buildings); the rest use a typical height for the building type, and the view says so. Drag to turn, scroll to zoom.
- Open a need and an arrow links the household to the offer it was matched with (dashed blue for a lead).

## The AI feature

**Matches needs to resources, cites the availability it used, escalates life-critical cases to a person, and never promises a resource it can't confirm.**

1. **Decision = rules** (`web/src/lib/matcher.ts`), following the sample pack README. Life-critical needs go first. A match needs a confirmed resource of the right type that is working (grid only while its zone has power; a generator only until `available_until`) and has room. An unconfirmed offer is only a lead.
2. **Every statement cites the CSV fields it used** ("Evidence used" in each need).
3. **Missing or unclear means a person:**
   - R-07 has no capacity.
   - R-09 says "a few crates, ask first".
   - R-06 says "1 freezer load", but its note says "two empty shelves".
   - H-116 "P. Lind" looks like a duplicate of H-107 "Petra Lind".

   Each of these is handed to the coordinator, never guessed.
4. **Life-critical matches always wait for a person** ("I confirmed this by phone").
5. **Optional LLM wording** (`web/src/app/api/explain/route.ts`, via OpenRouter) can only reword the rule result. `web/src/lib/aiGuard.ts` rejects the text if it:
   - uses a number not in the data,
   - cites a field that isn't in the evidence,
   - promises anything, or
   - leaves out that a person must act.

## The 11:30 operator update

Storm Ilse took down the north feeder at 11:20 (`data/updates/2026-12-18-1130/`). The app keeps both snapshots: the **09:30 / 11:30** switch at the top of the queue flips between them, and "Changed since 09:30" lists what the matcher decided differently, computed from the two runs. The original sample pack is untouched.

## Ask: "where do I find medical help?"

The box at the top of the map. Put `ANTHROPIC_API_KEY=` in `web/.env.local` (never in git) to let the Anthropic API read the question; without it, keywords are used and the screen says so. The model only picks one kind of help. The offers are found by code (`web/src/lib/ask.ts`), trusted people first, and shown with numbers on the 2D and 3D map.

The black **You** dot is a fake position (tap the map to move it). Ask lists confirmed offers first, then your trusted people, then the closest, with the distance on the drawn map.
