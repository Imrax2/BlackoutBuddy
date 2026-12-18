# Team log

Every decision and the reason behind it, plus every use of an AI tool (card rule).
"Claude proposed" rows were suggested by the AI. The team should confirm each one, or change it, and rewrite the reason in its own words.

| Date and time | Who | Decision / AI use | Reason |
|---|---|---|---|
| 2026-12-18 09:21 | team | The product centres on a map of who has what and who needs what | Fastest way to see the situation at a glance |
| 2026-12-18 09:09 | AI use: Claude (Claude Code) | Brainstormed offline comms (building Wi-Fi hub, LoRa/Meshtastic, BLE mesh) | Ideas only |
| 2026-12-18 09:27 | team | First prototype on real Sarajevo OpenStreetMap buildings; dropped when the official sample pack arrived | Sample pack is required data |
| 2026-12-18 09:38 | team | Web app in Next.js; mobile app in Kotlin (Imran) | Web covers laptop and PC users |
| 2026-12-18 09:39 | AI use: Claude (Claude Code) | Wrote the Next.js app on the sample pack: CSV loader, matcher, street map, sidebar, AI explain route, guard, 22 tests | The team must review it and be able to explain every part |
| 2026-12-18 10:02 | Claude proposed, team to confirm | Schematic street map instead of a geo map (replaced later the same day, see below) | The CSVs have addresses but no coordinates; placing points would be made-up data |
| 2026-12-18 10:01 | Claude proposed, team to confirm | Colour = status only, icon = resource type | The first version had too many colours to learn |
| 2026-12-18 10:01 | Claude proposed, team to confirm | Rules decide every match; the LLM may only reword, and code rejects new numbers, unknown citations and promises | AI rule: no invented numbers or matches; results the team can explain |
| 2026-12-18 10:01 | Claude proposed, team to confirm | Capacity is compared only when both sides share a unit and an exact number; otherwise "unclear", and a person checks | AI rule: never fill a gap with a guess (R-06, R-07, R-09) |
| 2026-12-18 10:01 | Claude proposed, team to confirm | H-116 "P. Lind" is flagged as a possible duplicate of H-107 and not auto-merged | Same address and initial plus surname; a person must call |
| 2026-12-18 10:01 | Claude proposed, team to confirm | Phone charging assumes one phone per socket, and the app says so | The only assumption in the matcher; made visible on purpose |
| 2026-12-18 10:02 | Claude proposed, team to confirm | Resident view hides phone numbers and life-critical details | Health data is sensitive |
| 2026-12-18 10:10 | team | Show the sample households on a real OpenStreetMap map of a US town; replace the Font Awesome icons (no lightning bolts); redesign so it does not look AI-made | Team feedback on the first version |
| 2026-12-18 10:12 | AI use: Claude (Claude Code) | Wrote `scripts/place_on_osm.py`: downloads OSM buildings and streets for Fall Creek, Ithaca, NY, maps the 4 sample streets to 4 nearby real streets and puts each address on a real building in house-number order | Team must check the placement is clearly labelled as illustrative |
| 2026-12-18 10:12 | Claude proposed, team to confirm | Placement is drawn, never used as data: the CSVs, matcher and AI citations keep the sample addresses, and the map says Linden Hill is fictional | Fictional medical needs must not read as facts about real homes |
| 2026-12-18 10:18 | Claude proposed, team to confirm | Map drawn as our own SVG from OSM geometry, not map tiles | No tile server needed during the demo; our colours stay readable on a quiet base |
| 2026-12-18 10:17 | Claude proposed, team to confirm | Icons: Lucide outline icons in grey, no bolt anywhere; the logo is the BlackoutBuddy mascot (web/public/logo.svg) | Team disliked the Font Awesome set |
| 2026-12-18 10:20 | AI use: Claude (Claude Code) | Restyled the app with the design-taste-frontend skill: style "achromatic ledger" (seed 1165895389), one typeface (Geist), colour only on status | Fewer colours, readable at a glance; checked with the skill's inspector at 1440, 768 and 390 px |
| 2026-12-18 10:20 | Claude proposed, team to confirm | Status colours cut to three: red = life-critical, black = needs help now, blue = confirmed offer; a lead is a dashed outline, not a fourth colour | The first map still had six colours to learn |
| 2026-12-18 10:43 | team | Add a 3D map view and a People table where the coordinator stars the people they already know and trust | Team request |
| 2026-12-18 10:46 | AI use: Claude (Claude Code) | Wrote the 3D view (three.js, real OSM outlines raised to height) and the People table with trust stars | Team must review |
| 2026-12-18 10:46 | Claude proposed, team to confirm | Building heights: OSM `height` or `building:levels` where tagged (29 of 449 buildings), otherwise a typical height for the type; the 3D view says so on screen | AI rule: never present a guess as a fact |
| 2026-12-18 10:55 | Claude proposed, team to confirm | Trust is the coordinator's own note, saved in the browser only; it never changes a match and never makes an offer "confirmed" | Matches must stay explainable from the CSV evidence |
| 2026-12-18 11:30 | team | Hackathon twist: operator notice. Zones A and B out of power, estimate for Birch Lane withdrawn, back 21 Dec 12:00 at the earliest, zones C and D on | Hand-in scenario |
| 2026-12-18 11:45 | AI use: Claude (Claude Code) | Handled the twist as a second dated snapshot (11:30) next to the original (09:30), with a "Changed since 09:30" list computed from the two matcher runs. Code needed only one new rule | Original pack stays unchanged; the matcher re-plans from the data |
| 2026-12-18 11:45 | Claude proposed, team to confirm | The estimate is shown as an estimate ("estimated back 21 Dec 12:00"), never as a fact. "At the earliest" is only in the notice text, so the notice is shown verbatim in the app | The CSV cannot say "earliest" |
| 2026-12-18 11:45 | Claude proposed, team to confirm | New rule: an offer with an end time is compared with the need zone's expected_back. If it ends before, a person must check it. If it ends after, the reason says the estimate is only an estimate. No durations are invented | AI rule: never invent dates or numbers |
| 2026-12-18 11:45 | Claude proposed, team to confirm | Processing order is unchanged (life-critical first, then oldest report). Samuel Park's insulin need (registered 10 Oct) is therefore handled before the two reported today. No capacity clash in this data | Team to decide if "reported today" should rank first |
| 2026-12-18 12:00 | team | Add an AI feature: ask "where do I find medical help?" and see the offer on the map, favourites first | Team request |
| 2026-12-18 12:00 | AI use: Claude (Claude Code) | Wrote the Ask box, `/api/ask` (Anthropic API) and `lib/ask.ts` | Team must review |
| 2026-12-18 12:00 | Claude proposed, team to confirm | The model only turns the question into ONE kind of help from a fixed list. Code finds and ranks the offers, so the AI can never invent a person, place or number. Only the question text is sent, no names, addresses or phones | AI rule: work from evidence, never guess |
| 2026-12-18 12:00 | Claude proposed, team to confirm | Ranking: confirmed and working offers first, then trusted people (favourites) first inside that group, then unconfirmed leads. Offers whose power is out are dropped and counted. "Medical help" is ambiguous, so it shows medicine cooling and medical device power together. A person still confirms | Never present a guess or a lead as fact |
| 2026-12-18 12:00 | Claude proposed, team to confirm | Without an API key (or if the call fails) the question is matched by keywords and the screen says so | The app must still work offline |
| 2026-12-18 12:15 | team | Add a fake position ("You") on the map so Ask finds the closest help | Team request |
| 2026-12-18 12:15 | Claude proposed, team to confirm | Ranking order is now: confirmed before lead, then favourites, then the closest. A favourite far away still beats a nearby stranger, as first asked. Distances are measured on the drawn map, where homes are placed on real Ithaca buildings for illustration, so they are not real distances. The You spot is a stand-in: tap the map (2D or 3D) to move it. A real phone location would replace it later | Placement is illustrative only |
| 2026-12-18 12:25 | team | The fake GPS starts on a random building in the black (no power) area | Team request |
| 2026-12-18 12:25 | AI use: Claude (Claude Code) | Wrote `fakeGps()` in `lib/mapgeo.ts`: picks a random building within 40 m of a street with no power that is not a registered home. Picked once per page load, so it changes on reload. Still movable by tapping the map | Stand-in for a phone location |

Times are local (CET) and come from the working session's timestamps, to the minute. A row stands at the time its work or decision came up, so rows are not in strict time order.
