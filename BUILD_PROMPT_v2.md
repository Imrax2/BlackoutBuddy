# BUILD_PROMPT_v2 — UI pass + 3D map (paste this to Claude Code or Codex/Astra)

You are working in the BlackoutBuddy repo (github.com/Imrax2/BlackoutBuddy), an Android app in Kotlin + Jetpack Compose. Code freeze is 14:00 today, so work in small commits and keep the app building after every step.

## Read first
1. `STRUCTURE.md` (where everything lives).
2. `DESIGN_v2.md` (attached / in this folder): tokens, type, components, screens, motion. It replaces the look in the old DESIGN.md.
3. Mockups for every screen: https://claude.ai/artifact/T3wYfUpgXMe1fmAxX1zaMk (Board A, Board B, Match detail, Map, Post a need). Names and numbers in the mockups are placeholders; always show the real data from the CSVs.

## Hard rules
- This is a UI pass. Do NOT change `domain/`, `data/`, `ai/` logic, match rules, trust levels, or tests. If a UI change needs new data, add a read-only helper in `ui/MainViewModel.kt`.
- `./gradlew :app:testDebugUnitTest` must still pass at the end (JDK 21).
- Work on a new branch `ui-v2` from `main`. One commit per step below, plain messages, no co-author or attribution lines.
- Life-critical matches still always need Eva's confirm. Leads are never shown as promises.

## Steps
1. **Fonts.** Download Plus Jakarta Sans (400,500,600,700,800) and JetBrains Mono (400,500,700) TTFs from Google Fonts into `app/src/main/res/font/` (lowercase file names). Add two `FontFamily`s in `ui/theme/Theme.kt` and rebuild the Typography with the DESIGN_v2 scale (body 17sp). Add `MonoStyle` helpers for numbers.
2. **Tokens.** Replace the colours in `ui/theme/Tokens.kt` with the DESIGN_v2 table (bg #000000, surface #111111, amber #FF9230, etc.) and add `amberGlow`, `amberTint`, text colours for each status. Radius card 22dp, sheet 28dp. Keep the Motion object as is.
3. **Shared parts** (`ui/components/`): restyle `TrustBadge`, `MatchCard`, `Parts.kt` (StatTile, EvidenceChip, WarningRow, primary/secondary buttons 56dp), `SlideToConfirm` (64dp, amber knob, "Slide when <name> says yes"), `Chrome.kt` PillNav (floating, sliding amber pill) and the offline pill. Add a `Glow` modifier (drawBehind with a blurred amber circle/rect, or `shadow` with amber `spotColor`/`ambientColor` on API 28+).
4. **Board = Board B** (the team picked it; ignore Board A in the mockups). `HeroNumber` = count of matches that need Eva now (from `MatchEngine.counts`), "people need you now", one dim line. `StreetBars` from zones + households. The most urgent match as one big card with a 56dp "Review and confirm", the next critical one as a compact card, then a "N matched · N waiting" row that expands to the full list with the Waiting section collapsed. Zero needing Eva: the number shows 0 in text colour and the line says "Nobody needs you right now". Keep the existing card-to-detail morph in `BoardHost.kt`.
5. **Match detail.** Match the mockup: Needs card → distance connector → Can help card with amber glow, AI reason sentence, evidence chips (from the existing `Cite` data), warnings, SlideToConfirm + Call / Draft SMS pinned bottom.
6. **Post a need.** 2-column NeedTiles (existing need types), Yes/No health risk, details field, 60dp "Send to Eva", the reassurance line, and the "Aa" text-size toggle (1.0× / 1.15×, saved in SharedPreferences, applied through a CompositionLocal density/fontScale wrapper).
7. **3D map (from the `web` branch).** The 3D map lives on branch `web` in `web/src/components/Map3D.tsx` (three.js + OrbitControls, real OSM outlines from `web/public/data/placement.json`, helpers in `web/src/lib/mapgeo.ts`). Port it into the Android app as a local web view:
   - `git fetch origin web` and copy `placement.json` (and anything `mapgeo.ts` needs) into `app/src/main/assets/map3d/`.
   - Write `app/src/main/assets/map3d/index.html` + `map3d.js`: a plain-JS version of Map3D.tsx (no React), with `three.module.js` and `OrbitControls.js` copied into the same folder so it works offline (no CDN).
   - Restyle for the dark theme: ground #050505, roads #161616, buildings #1A1A1A; buildings of households in a zone WITH power get amber emissive (#FF9230, intensity ~0.6) so they glow; no-power street painted #2A2A2A; life-critical households get a red (#E5484D) marker that pulses; helpers get an amber marker.
   - Kotlin side: `ui/map/Map3DView.kt` = `AndroidView { WebView }` with JavaScript on, `WebViewAssetLoader` serving `assets/map3d/`, transparent background. Push state with `evaluateJavascript("window.bb.setState(${json})")` (zones power, households, needs, resources, selected id). JS calls back through `@JavascriptInterface` `Android.onSelect(householdId)` and `Android.onZone(zoneId)`.
   - `MapScreen.kt`: Map3DView full screen, legend chip + recenter button on top, ZoneSheet (DESIGN_v2) at the bottom. Toggling a zone still goes through the existing ViewModel/Repository so matches recalculate.
   - If the WebView fails to load, fall back to the current 2D `MapScreen` drawing so the demo never breaks.
8. **Motion pass.** Window/bar light-up stagger on zone change, critical pulse, press scale, PillNav slide, reduced-motion fallbacks.
9. **Check.** Run the unit tests, build a debug APK, and open every screen on a phone or emulator at font scale 1.0 and 1.3. Fix anything clipped. Then push the branch and tell me what changed per screen.

## Done when
All four screens match the mockups in spirit (true black, amber light, mono numbers, big targets), the 3D map shows on the Map tab offline, tests pass, and nothing in matching or AI behaviour changed.
