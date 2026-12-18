# BlackoutBuddy project log

**Burch SaaS Hackathon · Card 5 · 18 December 2026 · Sarajevo time (CET)**

BlackoutBuddy helps Eva, a neighbourhood coordinator, find working offers of help during a power cut. The Android and web apps use the same fictional Linden Hill sample of 18 households and places, 12 requests, 9 offers and 4 power zones.

**Status at 12:40** — Android build 1 was installed on the test phone. The debug build passed all 66 Kotlin unit tests and all 4 JavaScript map tests. The team’s 13:45 development stop and 14:00 code freeze were still ahead.

| Workstream | Lead | Work recorded |
|---|---|---|
| Android and design | Imran | Kotlin, Jetpack Compose, matching, AI intake, offline map, interface and device testing |
| Web and pitch | Isak | Next.js app, maps, People and favourites, Ask, mascot and pitch input |
| Presentation and QA | Tarik | Five-slide presentation, animation preview, speaker notes, timing and judge questions |
| Business and documentation | Rijad | Team decisions, AI use and a one-page business plan draft |

## How the project developed

| Time | Milestone | Outcome |
|---|---|---|
| 09:09–09:39 | Scope and roles | The team explored offline communication options, chose the outage coordination problem and split work between Android and web. The official sample pack replaced the early Sarajevo prototype. |
| 09:39–10:16 | First working flows | The web prototype loaded CSVs and displayed a map and queue. Android gained CSV parsing, ten matching rules, Board, zone toggles, a demo clock, match detail, confirmation, SMS drafting and manual need entry. |
| 10:17–10:58 | Maps and first builds | The web team placed fictional addresses on illustrative OpenStreetMap geometry, added 3D buildings and built the People table. Android gained the Gradle wrapper, rule tests, a project guide and its first native build. |
| 11:01–11:34 | Design and pitch | The team recorded decisions and AI use, selected Board B and prepared pitch material. Android bundled Plus Jakarta Sans and JetBrains Mono, added street power bars, an urgent review card, larger touch targets, a saved text-size option and seven need tiles. |
| 11:30–12:03 | Storm Ilse | Both apps incorporated the operator update. Web added a comparison with 09:30. Android added the storm banner, water and generator warnings, offline Three.js assets, a 2D fallback, reduced motion and large-text fixes. The combined Android build passed 36 tests before integration into main at `154dd36`. |
| 12:00–12:25 | Web search and positioning | Ask mapped a question to a help category. Code ranked working offers using confirmation, favourites and illustrative distance. A movable simulated position let the team demonstrate nearby help. Keyword search remained usable without AI. |
| 12:02–12:14 | Android handoff and intake | Codex integrated the design branch while preserving concurrent team edits. Residents could type or dictate a request, review cited suggestions and edit the fields before submitting. The team changed the accent to web blue on black while keeping the critical red. Commits `5ea160a` and `7401062`. |
| 12:16–12:26 | Android QA | The team prioritised lost approvals, then addressed AI guarantees, shared capacity, quantity parsing, counters, activation times and map interaction. The findings and regression checks are recorded below. |
| 12:27–12:33 | Household view and identity | Pulling down the sheet revealed more map. Pulling up restored the counts. Roofs, 2D pins and linked names opened household information. The web mascot became the Android launcher icon and Board mark. Commits `61eaf60`, `3268b39` and `ee4e62c`. |
| 12:33–12:38 | Match detail and final checks for this snapshot | Short explanations, labelled evidence, quoted notes, a phone contact row and editable SMS drafts replaced the technical first view. Raw citations remained expandable. The team updated the Anthropic configuration and checked all four Android screens. Commits `8a241d1` and `312f9e4`. |

## Decisions that affect residents

**The rule engine owns every match and trust level.** It checks activation, type, power, availability, capacity and possible duplicates. Life-critical cases take priority. Within that group, Android uses activation time and then the need ID. Eva must confirm life-critical matches by phone. Leads and unclear offers stay in review.

**The storm is a dated scenario.** At the 11:30 demo time on 18 December, Birch Lane had been off since 06:40 and Mill Street since 11:20. Orchard Row and Harbour Road had power. Restoration was stated as “21 Dec, 12:00 at the earliest.” Android tests checked N-08 → R-04, N-09 → R-01 with Eva’s confirmation required, N-11 → R-02 and no working match for N-06.

**Residents review their own words.** Understand requests structured JSON with a category, health risk, details, quotes, missing fields and a follow-up question. Code checks the seven allowed categories and checks each quote against the input. Unclear health risk defaults to life-critical. Submission runs the rules. Offline or rejected AI responses leave manual controls available.

**Households can both need and offer help.** Needs includes waiting requests. Has includes unused offers and appears first for places. Opening an offer shows which requests it covers or which still need review. The resident flow hides phone numbers and other households’ life-critical details. Call opens the dialler. Text opens an editable draft for the selected contact, and the person using the phone decides whether to send it.

**The map is illustrative.** The web team used building outlines from Fall Creek, Ithaca, New York, with attribution to OpenStreetMap contributors under ODbL. The sample addresses remain authoritative. The web position and distances are simulated. The Android map bundles its assets locally.

## Android bug report and fixes

The supplied partial-interpreter report recorded 51 passes and 20 failures across 71 checks on each of three runs. It grouped the failures into 11 findings. The team added targeted regression tests and separately checked the phone UI. The original 71-check harness was not rerun.

| Time | Finding | Change and regression evidence | Commit |
|---|---|---|---|
| 12:18 | BB-01 · Lost approval | Approval follows the need, resource and availability window. Switching C off or reaching 23 Dec at 09:00 restores the critical marker and Eva’s review task. Restoring power does not restore approval. | `311331c` |
| 12:18 | BB-02 · False guarantees | Rejected invented guarantees, prior approvals and unsupported warnings. Pending explanations use wording derived from the rules. | `6fe40b9` |
| 12:21 | BB-03 · Shared capacity | Reserved finite units once. Seven phones leave five of twelve sockets. Two 10 L/day requests share 40 L for two days. Duplicates consume no extra stock. | `82921f6` |
| 12:20 | BB-04 · Quantity parsing | Checked grouped wattage, lowercase units, spelled-out watts and fractional litres. Ambiguous quantities go to review. | `f65e6de` |
| 12:20 | BB-05 · Overload | A 500 W offer accepts 499 W and 500 W. At 501 W the engine excludes that offer and keeps the critical request visible. | `f65e6de` |
| 12:20 | BB-06 · Unreadable demand | “Twenty phones” prompts a quantity check before confirmation. | `f65e6de` |
| 12:22 | BB-07 · Coverage count | Only confirmed coverage counts. With C off, three unclear charging requests remain unresolved. | `dfc7a49` |
| 12:22 | BB-08 · Activation age | A simulated outage records its start. Newly active N-10 starts at 0m. N-09 shows 10m at the demo time. | `dfc7a49` |
| 12:23 | BB-09 · Map trust | H-112 appears as a lead and H-115 appears as unclear when C is off. The map distinguishes these from confirmed helpers. | `2b34598` |
| 12:24–12:26 | BB-10 · Pinch selection | Multi-touch, drag and cancellation suppress taps. Both release orders and a subsequent single tap were tested. | `baca95c`, `da0a9ea` |
| 12:24–12:26 | BB-11 · Stale roof | Removed households leave the scene, tap targets and animations. A repeat tap on the former roof cannot select the removed home. | `baca95c`, `da0a9ea` |

At 12:31, the team fixed a black screen at maximum zoom-out. The camera now moves the fog boundary with viewing distance. The regression test checks the centre roof at maximum zoom with the sheet open and collapsed (`61eaf60`).

## AI use by time

All times are Sarajevo local time on 18 December 2026. The team and web logs supply the early entries. Later entries use the Android working session, phone observations and commit times. A range groups related work. Approximate times are marked with ~. The entries summarise requests and outcomes, without private transcripts or credentials.

### Development, design and pitch

| Time | Lead | Tool | Task and output | Review or decision |
|---|---|---|---|---|
| 09:09 | Isak | Claude Code | Explored local Wi-Fi, LoRa and Bluetooth mesh for outage communication. | Kept as ideas. The demo uses bundled data and local matching. |
| 09:13 | Rijad | Gemini 4 Hydrogen in Antigravity | Reviewed the brief and four CSVs. Drafted a decision log and one-page business plan. | Rijad filled in team roles and early decisions. |
| 09:30 | Tarik | ChatGPT Astra 6.3 Extra High | Outlined the pitch and prepared an initial presentation draft. | The prototype and test results would supply the demo material. |
| 09:30–11:51 | Tarik | ChatGPT Astra 6.3 | Refined five slides, mascot motion, a video preview, speaker notes and timing. | The team record describes layout and timing checks for a four-minute pitch. |
| 09:39–10:00 | Isak | Claude Code / Opus 5.5 | Built the first Next.js flow with a CSV loader, matcher, map, sidebar, AI explanation guard and tests. | The web report records 22 initial passing cases. |
| 09:58–11:07 | Imran | Claude Code / Opus 5.5 | Built the native app, data models, rule engine, screens, explanation layer, local fallback, tests and developer guide. | The team retained the rules as the authority on matching and required Eva to confirm critical cases. |
| 10:05 | Imran | Claude Opus 5.5 | Developed the initial mobile design, colour palette and implementation brief. | The team later selected Board B. |
| 10:12 | Isak | Claude Code | Wrote the placement script for OpenStreetMap building outlines. | Sample addresses stayed authoritative. Real geometry serves as an illustration. |
| 10:20 | Isak | Claude Code | Refined the web layout and simplified colours and icons. | The web report records checks at 1440, 768 and 390 pixels and one unresolved spacing warning. |
| 10:46 | Isak | Claude Code | Built the 3D view and People table with favourites. | Browser checks covered building markers, match arcs and saved favourites. |
| 11:11–12:04 | Imran | Claude Opus 5.5 and OpenAI Codex | Prepared the second design, mockups, storm scenario, 3D Android port, intake specification and handoff. | The team chose the urgent-first board, quote checks, editable fields and household drill-down. |
| 11:17 | Isak | ChatGPT | Generated the project mascot. | The web branch stored the SVG. Android later reused the same paths. |
| 11:45 | Isak | Claude Code | Added the 11:30 storm snapshot alongside 09:30 and computed which matches changed. | Web tests covered newly active needs, power loss, capacity and restoration estimates. |
| 12:00 | Isak | Claude Code | Built Ask to turn a question into a help category. | Code ranks offers. The web report records keyword fallback tests and leaves live web AI calls unverified. |
| 12:02–12:03 | Imran | OpenAI Codex | Inspected both Android branches, integrated the storm and v2 screens, and preserved team-log edits. | JDK 21 debug build and 36 unit tests passed. |
| 12:04–12:13 | Imran | OpenAI Codex | Added free text, speech recognition, strict JSON, quote checks, an editable review card and a private intake call log. | 44 unit tests passed. Phone testing exposed an obscured result card, which moved to the top. |
| 12:13–12:14 | Imran | OpenAI Codex | Replaced the orange accent with blue across controls, navigation, powered areas and both maps. | Kept the black theme and red critical states. Rebuilt and retested. |
| 12:16–12:18 | Imran | OpenAI Codex | Investigated the supplied bug report. Bound approvals to valid pairings and blocked unsupported AI assurances. | Tested both critical loss cases and synthetic false claims. |
| 12:19–12:22 | Imran | OpenAI Codex | Fixed quantity parsing, capacity allocation, water coverage, confirmed counts and activation ages. | Tested boundary loads, unreadable amounts, shared supplies, priority and duplicates. |
| 12:22–12:26 | Imran | OpenAI Codex | Separated map trust states, cancelled multi-touch selections, removed stale roofs and added an integration replay. | 62 Kotlin tests passed. The map suite grew to four passing JavaScript tests. |
| 12:25 | Isak | Claude Code | Added a movable simulated starting point near an unpowered street. | The location is for demonstration only. |
| 12:27–12:33 | Imran | OpenAI Codex | Added the draggable map sheet, household links, resident privacy, zoom fix and Android mascot. | Phone checks covered pull-down, pull-up, household switching and Community Centre offers. Maximum zoom was checked in the map replay. |
| 12:33–12:36 | Imran | OpenAI Codex | Rewrote explanations, added evidence rows and expandable raw citations, and connected the call and text buttons. | Reviewed the phone layout and corrected a shortage message. Tests checked that helper drafts address the right person. |
| 12:36–12:38 | Imran | OpenAI Codex | Applied the requested Anthropic API version and local model, rebuilt, installed and checked the app. | Verified the local key was ignored by Git, the live explanation passed validation, and the original font scale was restored. |
| 12:40–12:42 | Imran | OpenAI Codex | Compiled this separate project log and timestamped AI-use record. | Cross-checked commit history, team notes, web reports and observed test results. The existing team log was preserved. |

### AI calls observed in the Android app

These are observed demo interactions. Background explanation calls are grouped because the in-memory call log is not a permanent audit trail. The phone times below are distinct from the fixed 11:30 scenario clock.

| Approximate time | Service | Test input or task | Observed result |
|---|---|---|---|
| ~12:10 | Anthropic intake | Warm insulin | Medicine cooling with a critical flag and supporting quotes. Submitting required Eva to confirm. |
| ~12:11 | Anthropic intake | Charging a phone | Phone charging with a non-critical flag and supporting text. |
| ~12:11 | Anthropic intake | Partial Bosnian oxygen request | The type remained unclear. The app showed a follow-up in the speaker’s language. |
| ~12:12 | Anthropic intake | Complete Bosnian request about an oxygen machine needing electricity | Power for a medical device with a critical flag. Separate quotes supported the need and health risk. |
| ~12:12 | Anthropic intake | General request for help | The app asked what kind of help was needed and kept the safe critical default. |
| ~12:37 | Anthropic explanation | Rosa’s proposed generator match after the configuration change | The app displayed a checked explanation, the original evidence and the requirement for Eva to confirm. |

The last debug build used `claude-haiku-5-5` and API version `2023-06-01`. The earlier intake examples preceded that change. Local credentials stay out of Git. The debug APK contains the key and must remain private.

## Verification

- **Android** — JDK 21 built the debug APK. All 66 Kotlin tests passed with zero skips. Four JavaScript tests passed, including a 390 × 844 replay using the bundled Three.js camera, controls and raycaster with a simulated renderer.
- **Phone** — Board, Map, Match detail and Post a need were inspected at system font scales 1.0 and 1.3. The original 1.0 setting was restored. Household selection, both sheet gestures and the raw evidence toggle were checked. Android resolved the SMS intent to its messaging app. No message was sent. Microphone transcription was not verified end to end.
- **Web** — The [web test report](https://github.com/Imrax2/BlackoutBuddy/blob/bbf51222e484d0cdf148dc58d9aa8c3f70a65618/docs/TEST_RESULTS.md) records 22 passing cases in its original run. The [later README](https://github.com/Imrax2/BlackoutBuddy/blob/bbf51222e484d0cdf148dc58d9aa8c3f70a65618/web/README.md) lists 33 checks. The Android verification run did not rerun the separate web suite.

### Reproduce the Android checks

```powershell
./gradlew :app:testDebugUnitTest :app:assembleDebug
node --test app/src/test/js/*.test.mjs
```

## Project records

This snapshot covers [Android through 312f9e4](https://github.com/Imrax2/BlackoutBuddy/tree/312f9e43b00c912c32faa0d214a2102faa397066) and [web through bbf5122](https://github.com/Imrax2/BlackoutBuddy/tree/bbf51222e484d0cdf148dc58d9aa8c3f70a65618). The [team decision log](team-log.md), [web development log](https://github.com/Imrax2/BlackoutBuddy/blob/bbf51222e484d0cdf148dc58d9aa8c3f70a65618/WEB_LOG.md), [design brief](DESIGN_v2.md) and [Android project guide](STRUCTURE.md) provide the underlying records. The 12:45 mentor checkpoint, pitch rehearsal and code freeze were scheduled after this snapshot.
