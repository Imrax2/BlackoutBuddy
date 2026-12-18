# Results from our own testing

## Automated: `cd web && npm test` (22 cases, 22 pass, 18 Dec 2026)

All cases run against the real sample pack. Cases 13–16 change one value in a copy of it.

| # | Case | Expected | Result |
|---|---|---|---|
| 01 | Load the CSVs; H-104 address has a comma in quotes | 18 households, 12 needs, 9 resources; address intact | pass |
| 02 | Order | Life-critical N-01, N-02 processed first | pass |
| 03 | N-01 insulin | R-01 proposed; coordinator must confirm | pass |
| 04 | N-02 oxygen 300 W | R-03 (up to 500 W, generator until 23 Dec 09:00) proposed; coordinator must confirm | pass |
| 05 | N-03 phone charging | R-02 matched; R-07 "unclear" because capacity is missing | pass |
| 06 | N-04 water 10 L/day | R-05 matched; "40 litres ÷ 10 litres a day = 4 full days" | pass |
| 07 | R-09 "a few crates, ask first" | Unclear; no number invented | pass |
| 08 | N-05 P. Lind | Possible duplicate of H-107 Petra Lind; not matched; person checks | pass |
| 09 | N-06 freezer | "1 freezer load" vs note "two empty shelves": unclear, handed off | pass |
| 10 | N-07 warm room | R-04 matched (grid, zone C has power) | pass |
| 11 | N-08 to N-11 | Not active (their zones have power) | pass |
| 12 | N-12 hot meals | R-08 unconfirmed: lead only | pass |
| 13 | Zone C loses power | R-04 (grid) not working; N-07 no longer matched | pass |
| 14 | Clock set to 24 Dec | R-03 generator stopped; N-02 has no match | pass |
| 15 | Zone B loses power | N-09 becomes active and goes to the coordinator | pass |
| 16 | 4 more insulin needs | The 5th doesn't fit in "4 households" | pass |
| 17 | AI text that only uses the evidence | Accepted | pass |
| 18 | AI says "48 hours" | Rejected: invented number | pass |
| 19 | AI says "will definitely get" | Rejected: promise | pass |
| 20 | AI cites `R-01 temperature` | Rejected: not in the evidence | pass |
| 21 | AI leaves out the hand-off | Rejected | pass |
| 22 | AI cites nothing | Rejected | pass |

## Matcher output on the sample pack

| Need | Who | Status | Resource |
|---|---|---|---|
| N-01 | Mira Holt, insulin | coordinator must confirm | R-01 Community Centre |
| N-02 | Rosa Ferreira, oxygen | coordinator must confirm | R-03 Ben Carver (same landing) |
| N-03 | Karl Jensen, 2 phones | matched | R-02 Community Centre (R-07: capacity missing) |
| N-04 | Petra Lind, water | matched | R-05 Omar Said, 4 days at 10 L/day |
| N-05 | P. Lind, water | person must check | possible duplicate of N-04 |
| N-06 | Ana Weber, freezer | person must check | R-06 capacity unclear |
| N-07 | Tom Ashby, warm room | matched | R-04 Community Centre |
| N-08 to N-11 | Zones B and C | not active | — |
| N-12 | Dario Costa, hot meals | lead only | R-08 not confirmed |

## Manual, in the browser

- The map shows the real streets of Fall Creek, Ithaca, NY, with Birch Lane (West Lincoln Street) drawn black for no power, and each household marked by status with a grey type icon. ✔
- The map key counts match the data: 2 life-critical, 6 need help now, 6 confirmed offers, 1 lead, 3 only if power goes. ✔
- Opening N-01 draws an arrow from 6 Birch Lane to the Community Centre. ✔
- "I confirmed this by phone" on N-02 moves it to Matched, shows "Confirmed 09:30", and "Waiting" drops from 5 to 4. ✔
- With no OpenRouter key, "Explain this match" says no key is set and the rule result stands. ✔
- Phone width (375 px): the queue, the detail and the map show one at a time with a bottom bar; the map zooms to the households. ✔
- Design check (design-taste-frontend inspector, production build, 1440 / 768 / 390 px): 0 fails (the old design had 3). One warning stays: at 1440 px the inspector measures content stopping 167 px short of the right edge; we have not traced which element it means. ✔
- Resident view: map marks show no names and no red; life-critical cases read as "Needs help now". ✔
- 3D view: renders the real outlines with markers, opening a need draws a white-cased arc between the two roofs. ✔
- People tab: 18 rows, starring a person sorts them to the top, shows a star on the 2D map and in the key, and survives a reload (browser storage). ✔
- Operator update (11:30): automated tests 23 to 29 (zones, the three Mill Street needs wake up, R-06 stops working, shared capacity, offer end time against the estimate, water coverage). 09:30 / 11:30 switch in the browser reproduces the original numbers at 09:30 (8 active, 5 waiting, 3 matched, 4 not yet) and shows 11 / 6 / 5 / 1 at 11:30; Mill Street turns black on the map. ✔
- Ask: tests 30 to 32 (keywords never guess, ranking with favourites, medical help covers two types, offers without power dropped). In the browser without a key: "where do I find medical help?" shows Ben Carver and the community centre, numbered on the map. ✔
- **Not tested yet:** live Anthropic call for Ask (no key set here); a live OpenRouter call (no key on the dev machine).
