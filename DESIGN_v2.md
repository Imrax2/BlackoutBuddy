# BlackoutBuddy — DESIGN_v2.md (UI pass, Dec 18)

Replaces the look in DESIGN.md. Logic, rules, data and AI behaviour stay exactly as they are.
Mockups: https://claude.ai/artifact/T3wYfUpgXMe1fmAxX1zaMk · References: https://claude.ai/artifact/KdjCVCWW9GNQSKeY7PdWmf

## Idea: light shows who's okay
Things with power or help glow warm amber. Things without power are dark. A life-critical need glows red and pulses until Eva confirms it. That is the only decoration in the app. No gradients on cards, no left accent bars, no emoji.

## Tokens (ui/theme/Tokens.kt)
| Token | Hex | Use |
|---|---|---|
| bg | #000000 | every screen (true black, OLED pixels off) |
| surface | #111111 | cards |
| surfaceHigh | #1A1A1A | chips, inputs, sheet stats |
| sheet | #111111 + 1dp top line #2A2A2A | bottom sheets |
| line | #333333 | borders |
| text | #EEEEEE | main text |
| textDim | #B4B4B4 | secondary text (passes AA on #000 and #111) |
| amber | #FF9230 | power on, primary buttons, selected tab |
| amberGlow | #FF9230 @ 45% | glow around lit things (shadow/blur 18–30dp) |
| amberTint | #FF9230 @ 16% | badge/selected background |
| critical | #E5484D, text #FF9592 | life-critical only |
| confirmed | #30A46C, text #3DD68C | Confirmed badge |
| lead | #0090FF, text #70B8FF | Lead · not promised |
| unclear | #FFE629, text #F5E147 | Unclear / warnings (bg 8%, border 35%) |
| powerOff | #1A1A1A window, #2A2A2A zone | no power |

Badge = status colour at 16–20% alpha + its text colour. Radii: cards 22dp, sheets 28dp top, chips 10dp, buttons and pills fully round.

## Type
- Words: **Plus Jakarta Sans** (400, 500, 600, 700, 800). Numbers, times, distances, IDs, evidence: **JetBrains Mono** (400, 500, 700). Bundle both as TTF in `res/font` (the app must work offline).
- Scale (sp): hero number 112 mono 700 · display 28–30 / 800 / -2% tracking · title 19–21 / 700 · body 17 / 400 (minimum for anything a resident reads) · secondary 15 · label 13 / 600 · mono meta 13 · never below 12.
- Line height 1.1 for display, 1.4–1.45 for body.
- Respect system font scale. Add an "Aa" button (top right on Board B and Post a need) that bumps the app's own scale to 1.15×; store it in prefs.

## All ages rules
1. One primary action per screen, 56–64dp tall, full width or half width. Never two amber buttons together.
2. Touch targets ≥ 48dp (44 in the mockups' web px).
3. Plain words: "Eva must confirm", "Lead · not promised", "Nothing is promised until she does". No jargon, no ALL CAPS.
4. Colour is never alone: every status also has a word (badge text) and red cards also say "Life-critical".
5. Names before IDs: "Ben, Mill Street 1", IDs only inside evidence chips.
6. Times as "since 06:40 · back 18:00" and ages as "2h 28m", in mono.

## Components
- **WindowRow** (Board A hero): street label (12sp dim, 84dp wide) + 8 windows 22×24dp, radius 5. Off = #1A1A1A. On = amber + glow. Critical household = critical + glow + 1.4 s pulse (alpha 1 → .45). One row per zone from the data, windows = households in that zone (cap 8, extra counted).
- **StreetBars** (Board B): same data as WindowRow but 10dp-tall rounded bars filling the width.
- **HeroNumber**: 112sp mono amber with a soft amber text glow, then a 26sp line ("people need you now") and a 15sp dim line.
- **StatTile**: surface card, mono 30sp number, 13sp dim label. Amber number only for "need Eva".
- **MatchCard**: surface, 22dp radius, 16dp padding. Row 1: status dot + "Life-critical" (critical text) left, age mono right. Row 2: 19sp title written as a sentence ("Marta's insulin must stay cold"). Row 3: 15sp dim "From → To". Row 4: TrustBadge + distance mono. Life-critical cards get a 1dp #2A1414 border. Second and later critical cards may use the compact form (title + age on one row).
- **TrustBadge**: pill, 13sp 600, colours above. "Eva must confirm" uses amber tint.
- **EvidenceChip**: mono 12sp, #1A1A1A, 1dp #333, radius 10, e.g. `R-03.capacity = 1 box`.
- **WarningRow**: unclear bg 8%, border 35%, triangle icon, 15sp text.
- **SlideToConfirm**: 64dp pill, #1A1A1A, amber 52dp knob with arrow, label "Slide when <name> says yes". Under it two half-width secondary buttons (Call, Draft SMS).
- **PillNav**: floating, centred, 22dp from bottom, rgba(30,30,30,.92), 1dp #333; tabs Board / Map / Need; the amber selected pill slides between tabs (spring).
- **OfflinePill**: mono 12sp, 1dp #3A3A3A, "Offline · synced 09:28".
- **ZoneSheet** (Map): 28dp top radius, drag handle, "Zone A" label, 26sp title "Birch Lane has no power", mono time line, 3 StatTiles (needs / critical / helpers here), two buttons (amber "Show needs", secondary "If power returns").
- **NeedTile** (Post a need): 2-column grid, 84dp tall, radius 20, icon top-left, 16sp 700 label bottom. Selected = 2dp amber border + #1E1206 fill + faint glow.

## Screens
1. **Board** — Board B (Imran's pick, 11:12): one big number of people who need Eva now, street bars showing which streets have power, one big card for the most urgent match with "Review and confirm", a compact card for the next critical one, then "N matched · N waiting if power goes out" (tap opens the full list and the collapsed Waiting section). Board A is only a reference.
2. **Match detail** — back button, critical pill with age, 28sp title, Needs card → connector line with distance → Can help card (amber inner border + glow), AI reason as one 17sp sentence, evidence chips, warning row, SlideToConfirm + Call / Draft SMS pinned to the bottom.
3. **Map** — full-screen 3D map (see BUILD_PROMPT_v2 for the port), legend chip + recenter button on top, ZoneSheet at the bottom (peek 400dp, drag to expand). Tapping a building selects its household; tapping a zone opens its sheet.
4. **Post a need** — address line + Aa, "What do you need?" 30sp, 6 NeedTiles, "Is someone's health at risk?" Yes/No (Yes = critical style), details field (17sp), "Send to Eva" 60dp amber, under it "Eva calls you back. Nothing is promised until she does."

## Motion (keep the existing springs in Motion)
- Press: scale 0.97.
- Card → detail: shared-bounds morph (already in BoardHost) at the morph spring.
- Windows/bars: when a zone's power changes, crossfade colour + glow in ≤600 ms, staggered 30 ms per window left to right, so the street "lights up".
- Critical pulse 1.4 s; stops when confirmed.
- PillNav selection slides with the default spring.
- Reduced motion (animator scale 0): no pulse, no stagger, quick fades only.

## Copy
Sentence titles, not labels. Never say a lead is available. Never show a guess as a fact.
