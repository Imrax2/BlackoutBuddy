# BlackoutBuddy — DESIGN.md

Android app, Kotlin + Jetpack Compose, Material 3. Read this before building any screen.

## Feel
Calm, minimal but premium, dark by default (saves battery in an outage). Polish comes from motion and detail, not decoration. Every interaction must be useful: no gimmicks, no emoji on badges, no party tricks.

## Colours
Based on Linear (near-black + one accent), Apple's dark system colours (tested contrast on dark) and Citizen's redesign lesson (red only for real emergencies, colour by severity, so the app calms people instead of scaring them).

| Token | Hex | Use |
|---|---|---|
| bg | #08090A | screen background (Linear near-black) |
| surface | #1C1C1E | cards |
| surfaceHigh | #2C2C2E | raised cards, sheets |
| line | #545458 at 60% | borders, dividers |
| text | #F2EFEA | main text (warm white) |
| textDim | #EBEBF5 at 60% | secondary text |
| amber | #FF9F0A | accent: power ON, primary buttons (candlelight) |
| critical | #FF453A | ONLY life-critical |
| confirmed | #30D158 | confirmed badge |
| lead | #0A84FF | unconfirmed lead badge |
| unclear | #FFD60A | unclear / partial fit warnings |
| powerOff | #2B2D33 | zone without power |

Severity order: green confirmed, blue lead, yellow unclear, red life-critical. One accent (amber) for everything interactive.

Badges: colour at 20% alpha as background, full colour for the text.

## Type and shape
- Headline 26sp semibold, title 17sp semibold, body 15sp, label 12sp medium.
- Cards 20dp corners, pills fully round. Spacing 8 / 12 / 16 / 24.

## Navigation
Floating pill bottom nav with 3 tabs: Board, Map, Need. One highlight pill slides between tabs.

## Screens

### 1. Board (Eva's one view)
- Top: "Linden Hill" + status line "Birch Lane dark since 06:40 · back 18:00" with an amber or grey dot.
- Counter row with 3 numbers: Active needs, Matched, Need Eva.
- Match cards, life-critical first. Card: who + address, need type + details, arrow, offered by + address, trust badge.
- Trust badges: Confirmed / Lead · not promised / Unclear / Eva must confirm / No match.
- Life-critical cards: thin red left bar that pulses slowly (1.4 s) until confirmed, plus time since reported ("2h 28m").
- Inactive needs ("if power goes out" in zones that have power) sit in a collapsed "Waiting" section.

### 2. Map
- Drawn map, not Google Maps: 4 streets as rounded bands (Birch Lane A, Mill Street B, Orchard Row C, Harbour Road D).
- Zone with power = amber glow. Zone without power = #2B2D33. Need pins = red/white dots, resources = small icons.
- Tap a zone to toggle its power (demo "what if"). Colour crossfades, matches recalculate, broken matches turn red.

### 3. Match detail
- Opens by expanding the card in place; the rest of the screen blurs and fades back.
- Need block, resource block, AI reason in one plain sentence.
- Evidence chips: cited fields, e.g. "R-03.capacity = 1 device, up to 500 W".
- Warnings in yellow (unclear) (duplicate, unclear capacity, partial fit).
- Life-critical: plain slide-to-confirm "Confirm by phone". Secondary button "Draft SMS".

### 4. Post a need (resident)
- Type chips (medicine cooling, power for a medical device, food cooling, phone charging, drinking water, warm room, hot meals), details field, life-critical toggle, Submit.
- After submit: "You're matched to Ben, flat 1" card, or "Eva is checking".

## Motion
- Springs, not tweens. Default stiffness ~400, damping ~30. Morphs stiffness ~300, damping ~28.
- Press state: scale to 0.97, 120–200 ms.
- Card to detail: shared-bounds morph, 300–450 ms.
- List items: fade + slide 8dp in, stagger 30 ms.
- Zone power change: colour crossfade, max 600 ms.
- Nothing the user waits on takes longer than 600 ms.
- Respect reduced motion (animator scale 0): replace morphs with a quick fade.
- Toasts: small and minimal with a tiny status icon ("Match confirmed").
- Empty states: small illustration you can tap for the next step, never blank text.

## Copy
Human and short. "Eva must confirm", not "ESCALATED". Never say a lead is available.

## AI rules (from the card, must show in the UI)
- Every match shows the fields it used (evidence chips).
- Missing or unclear data is said plainly and handed to Eva.
- Never invent a number, date or match. Never show a guess as a fact. Never fill an empty field.
- Unconfirmed offers are leads, never promises.
- Life-critical matches always need Eva to confirm.

## Offline
Small "Offline · last synced 09:28" pill at the top when there is no network. Data cached locally (Room or a JSON file).
