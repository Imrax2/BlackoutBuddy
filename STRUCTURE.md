# Where things are

All code lives in `app/src/main/java/com/mega/blackoutbuddy/`. Paths below start from there.

## I want to change...

| Change | Edit this | Also touch |
|---|---|---|
| A match rule | `domain/MatchEngine.kt` (each rule has a `// Rule N` header) | its test in `app/src/test/.../domain/RulesTest.kt` (`ruleN_...`) |
| Ranking order of offers (rule 7) | `MatchEngine.matchNeed` | `RulesTest.rule7_preference_order` |
| Board sort order | `MatchEngine.run` | |
| Top counters (active / matched / need Eva) | `MatchEngine.counts` | |
| A CSV column (new or renamed) | `data/Models.kt` (`ZoneCols`, `HouseholdCols`, `NeedCols`, `ResourceCols` + the data class) | `data/SampleData.kt` |
| The sample data | `app/src/main/assets/*.csv` | expected results in `MatchEngineTest.kt` |
| The "current time" (demo clock) | `domain/AppClock.kt` | |
| SMS draft wording | `domain/SmsDraft.kt` | |
| AI prompt or output schema | `ai/AiPrompt.kt` (`SYSTEM`, `SCHEMA`, `payload`) | `ai/AiPrompt.kt` `validate()` |
| What the AI answer must pass | `ai/AiPrompt.kt` `validate()` | `AiPromptTest.kt` |
| AI model, key, timeout | `ai/AnthropicClient.kt`; key and model in `local.properties` (`ANTHROPIC_API_KEY`, `ANTHROPIC_MODEL`) | Debug only, falls back to `.env.local` (`ANTHROPIC_API_KEY` or `ANTHROPIC-API-KEY`). Keep keyed APKs private. |
| AI need intake | `ai/NeedIntake.kt` (prompt, schema, quotes, logging) | `ui/need/NeedScreen.kt`, `ui/need/SpeechInput.kt`, `ai/NeedIntakeTest.kt` |
| Badge labels and colours | `ui/components/TrustBadge.kt` | |
| Colours, spacing, corner radius, springs | `ui/theme/Tokens.kt` | |
| Fonts and sizes | `ui/theme/Theme.kt` | |
| A button, chip, card, warning row | `ui/components/Parts.kt` | |
| Screen state or a user action | `ui/MainViewModel.kt` | |
| Tabs / navigation | `ui/App.kt` | `ui/components/Chrome.kt` (`PillNav`) |

## Folders

**Root:** `MainActivity.kt` (entry), `BlackoutApp.kt` (app start), `AppGraph.kt` (singletons: repository, network, AI client).

**`data/`**: loading and holding data.
- `Models.kt`: data classes, CSV column names, `Trust`, `Match`, `Dataset`, time helpers, `Cite` (evidence text).
- `Csv.kt`: CSV parser. `SampleData.kt`: CSV rows to models.
- `Repository.kt`: live dataset, zone toggles, new needs, Eva confirmations.
- `Network.kt`: online/offline.

**`domain/`**: rules, no UI, no network.
- `MatchEngine.kt`: all 10 match rules, duplicates, sorting, counts.
- `AppClock.kt`: demo clock. `SmsDraft.kt`: SMS text.

**`ai/`**: explanation layer. Never decides eligibility or trust.
- `AnthropicClient.kt`: HTTP call. `AiPrompt.kt`: prompt, schema, validation.
- `AiCoordinator.kt`: queue, cache, offline fallback. `AiLog.kt`: call log. `AiView.kt`: result type.

**`ui/`**
- `App.kt`: navigation and nav pill. `MainViewModel.kt`: all screen state.
- `board/`: Board screen (`BoardScreen.kt` list, `BoardHost.kt` card-to-detail animation, `DebugSheet.kt` clock + AI log).
- `map/`: Map screen. `MapScreen.kt` picks 3D or the 2D fallback. `Map3DScreen.kt` = full-screen 3D map, legend, recenter, ZoneSheet. `Map3DView.kt` = the WebView bridge (`window.bb.setState`, `Android.onSelect/onZone/onFail`) and `map3dState()`. `Glyphs.kt` type icons.
- `app/src/main/assets/map3d/`: the 3D map page. `map3d.js` (plain JS port of the web branch's Map3D.tsx, dark restyle), `placement.json` (illustrative building positions), `lib/` local three.js r171 + OrbitControls + BufferGeometryUtils (no CDN).
- `detail/MatchDetail.kt`: match detail sheet.
- `need/NeedScreen.kt`: Post a need.
- `components/`: shared parts (`Parts.kt`, `MatchCard.kt`, `TrustBadge.kt`, `Chrome.kt`, `SlideToConfirm.kt`, `Motion.kt`).
- `theme/`: `Tokens.kt`, `Theme.kt`.

## Tests

`app/src/test/java/com/mega/blackoutbuddy/`
- `domain/RulesTest.kt`: one test per rule, small made-up data.
- `domain/MatchEngineTest.kt`: expected results on the real sample CSVs.
- `ai/AiPromptTest.kt`: AI answer validation. `data/CsvTest.kt`: parser.

Run them:

```
./gradlew :app:testDebugUnitTest
```

Gradle needs JDK 21 (Android Studio's bundled Java 25 is too new for Gradle 8.11).
