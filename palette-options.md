# BlackoutBuddy palette options

Built from the 194 references in colour-references.md. Each option fills the same tokens as DESIGN.md, plus a `badgeText` colour per status (the label colour inside a badge, because some solid colours are too dark to read on their own 20% badge). Contrast was computed with a script (WCAG 2.1 formula; badge background = status colour at 20% alpha over `surface`). AA for normal text needs 4.5:1.

Note on the current DESIGN.md: two badges fail AA for small text. Critical #FF453A on its badge is 3.94:1 and lead #0A84FF is 3.65:1. Every option below fixes that.

## Option 1: Candlelight 2025 (closest to what you have)
Mood: the current plan, updated to Apple's June 2025 dark colours, with readable badges.
Draws on: Linear (#08090A), Apple HIG dark system colours 2025 and increased-contrast values, Citizen's red-only-for-emergencies lesson.

| Token | Hex | Note |
|---|---|---|
| bg | #08090A | Linear |
| surface | #1C1C1E | Apple systemGray6 dark |
| surfaceHigh | #2C2C2E | Apple systemGray5 dark |
| line | #545458 at 60% | unchanged |
| text | #F2EFEA | warm white, unchanged |
| textDim | #AEAEB2 | Apple gray, increased contrast dark |
| amber (accent) | #FF9230 | Apple orange dark 2025 |
| onAmber | #08090A | button label on amber |
| critical | #FF4245 | badgeText #FF6165 |
| confirmed | #30D158 | badgeText #30D158 |
| lead | #0091FF | badgeText #5CB8FF |
| unclear | #FFD600 | badgeText #FFD600 |
| powerOff | #2B2D33 | unchanged |

Contrast: text/bg 17.38, text/surface 14.84, text/surfaceHigh 12.15, textDim/surface 7.69, onAmber/amber 8.93, badges: critical 4.58, confirmed 5.67, lead 6.03, unclear 7.22. All pass AA.

## Option 2: Warm Graphite
Mood: warm, soft near-black like paper in candlelight; every status built from one tested system.
Draws on: Radix Sand (warm greys), Radix step 9 / step 11 pairs, Flexoki and Gruvbox warmth, Bloomberg amber on black.

| Token | Hex | Note |
|---|---|---|
| bg | #111110 | Radix sand1 |
| surface | #191918 | sand2 |
| surfaceHigh | #222221 | sand3 |
| line | #3B3A37 | sand6 |
| text | #EEEEEC | sand12 |
| textDim | #B5B3AD | sand11 |
| amber (accent) | #FFC53D | Radix amber9 |
| onAmber | #111110 | |
| critical | #E5484D | badgeText #FF9592 (red11) |
| confirmed | #30A46C | badgeText #3DD68C (green11) |
| lead | #0090FF | badgeText #70B8FF (blue11) |
| unclear | #FFE629 | badgeText #F5E147 (yellow11) |
| powerOff | #2A2A28 | sand4 |

Contrast: text/bg 16.26, text/surface 15.14, text/surfaceHigh 13.71, textDim/surface 8.39, onAmber/amber 11.97, badges: critical 6.70, confirmed 7.04, lead 6.43, unclear 7.63. All pass AA.
Watch out: amber #FFC53D and unclear yellow #FFE629 sit close. Keep amber for buttons and power only, never on badges.

## Option 3: Ink and Ember
Mood: low-glare and gentle for night use, like a lantern on dark ink; the least clinical.
Draws on: Kanagawa (ink blues, ronin yellow), Gruvbox, Everforest, Rosé Pine (muted status colours).

| Token | Hex | Note |
|---|---|---|
| bg | #16161D | Kanagawa sumiInk0 |
| surface | #1F1F28 | sumiInk3 |
| surfaceHigh | #2A2A37 | sumiInk4 |
| line | #54546D | sumiInk6 |
| text | #DCD7BA | fujiWhite (warm) |
| textDim | #C8C093 | oldWhite |
| amber (accent) | #FF9E3B | roninYellow |
| onAmber | #16161D | |
| critical | #E82424 | badgeText #FF5D62 (peachRed) |
| confirmed | #98BB6C | springGreen |
| lead | #7E9CD8 | badgeText #7FB4CA (springBlue) |
| unclear | #E6C384 | carpYellow |
| powerOff | #363646 | sumiInk5 |

Contrast: text/bg 12.41, text/surface 11.26, text/surfaceHigh 9.75, textDim/surface 8.89, onAmber/amber 8.75, badges: critical 4.65, confirmed 5.06, lead 5.15, unclear 6.08. All pass AA, with the smallest margins of the four.

## Option 4: OLED Night (recommended)
Mood: true black that switches OLED pixels off, so the app itself saves battery in a blackout; sharp and calm.
Draws on: Radix Gray, Radix step 9 / 11 status pairs, Apple orange dark 2025, WHOOP and Ultrahuman (black-first), Bloomberg (warm accent on black).

| Token | Hex | Note |
|---|---|---|
| bg | #000000 | true black, OLED pixels off |
| surface | #111111 | Radix gray1 |
| surfaceHigh | #191919 | gray2 (sheets can use #222222, gray3) |
| line | #3A3A3A | gray6 |
| text | #EEEEEE | gray12 |
| textDim | #B4B4B4 | gray11 |
| amber (accent) | #FF9230 | Apple orange dark 2025 |
| onAmber | #000000 | |
| critical | #E5484D | badgeText #FF9592 |
| confirmed | #30A46C | badgeText #3DD68C |
| lead | #0090FF | badgeText #70B8FF |
| unclear | #FFE629 | badgeText #F5E147 |
| powerOff | #2A2A2A | gray4 |

Contrast: text/bg 18.10, text/surface 16.28, text/surfaceHigh 15.15, textDim/surface 9.11, onAmber/amber 9.41, badges: critical 7.26, confirmed 7.68, lead 6.98, unclear 8.41. All pass AA with the widest margins.

Why it's my pick: it gives the pitch a true line ("the app's own screen saves your battery"), has the strongest contrast of the four, and the orange accent stays clearly apart from the yellow "unclear" badge.
If true black feels too flat on cards, use Option 1 instead; it keeps Linear's near-black.

## Compose snippet (Option 4)

```kotlin
val Bg = Color(0xFF000000); val Surface = Color(0xFF111111); val SurfaceHigh = Color(0xFF191919)
val Line = Color(0xFF3A3A3A); val Text = Color(0xFFEEEEEE); val TextDim = Color(0xFFB4B4B4)
val Amber = Color(0xFFFF9230); val OnAmber = Color(0xFF000000); val PowerOff = Color(0xFF2A2A2A)
val Critical = Color(0xFFE5484D); val CriticalText = Color(0xFFFF9592)
val Confirmed = Color(0xFF30A46C); val ConfirmedText = Color(0xFF3DD68C)
val Lead = Color(0xFF0090FF); val LeadText = Color(0xFF70B8FF)
val Unclear = Color(0xFFFFE629); val UnclearText = Color(0xFFF5E147)
// Badge: background = status.copy(alpha = 0.20f), label = statusText
```
