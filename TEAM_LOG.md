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

Times are local (CET) and come from the working session's timestamps, to the minute. A row stands at the time its work or decision came up, so rows are not in strict time order.
