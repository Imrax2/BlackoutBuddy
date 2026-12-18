<div align="center">

<img src="public/logo.svg" alt="BlackoutBuddy logo" width="120" />

# BlackoutBuddy

**Neighbours helping neighbours when the power goes out.**

A web app that shows who has a generator, water or a working fridge, who needs insulin kept cold, and where to charge a phone, on a map of the street.

[Features](#features) · [Quick start](#quick-start) · [How the AI is kept honest](#how-the-ai-is-kept-honest) · [Project layout](#project-layout) · [Tests](#tests)

</div>

---

## What it does

During a power cut, a coordinator has a stack of needs and a stack of offers, and not much time. BlackoutBuddy puts both on one screen:

- A **queue** of needs, life-critical first, each with a status that says what a person has to do next.
- A **map** of the street in 2D or 3D, with the homes drawn on real buildings and the streets without power in black.
- **Rules, not guesses.** Every match is decided by plain code and shows the exact data fields it used.

> Linden Hill is a fictional neighbourhood from the hackathon sample pack (Card 5). For the demo its four streets are drawn on real streets in Fall Creek, Ithaca, New York. Map data © OpenStreetMap contributors (ODbL).

## Features

| | |
|---|---|
| **Needs and offers** | Needs are matched to confirmed, working offers with room. A life-critical match always waits for a person to confirm by phone. |
| **Status map** | 2D (SVG) and 3D (three.js) views, switched at the top right. Colour means status: red life-critical, black needs help, blue confirmed offer. |
| **Operator update** | A 09:30 / 11:30 switch replays the power company's notice. A "Changed since 09:30" list shows what the rules decided differently. |
| **Ask** | Type "Where do I find medical help?". The closest working help is numbered on the map. Favourites come first. |
| **People and favourites** | A table of everyone registered. Star the people you trust and they show a star on the map. |
| **Resident view** | Hides phone numbers, names and life-critical details. |
| **Plain-words explanation** | An AI can reword one match for a volunteer, but only from cited fields, and its text is checked before it is shown. |

## Quick start

Needs Node.js 22 or newer.

```bash
cd web
npm install
npm run dev
```

Open <http://localhost:3000>.

### Optional AI keys

The app works without any key: the Ask box falls back to keyword matching and the explanation button shows the rule result. To switch the AI on, copy the example file and fill it in. Never commit this file.

```bash
cp .env.example .env.local
```

| Variable | Used for |
|---|---|
| `ANTHROPIC_API_KEY` | Ask: reads the question and picks one kind of help |
| `ANTHROPIC_MODEL` | Model for Ask (default `claude-haiku-5-5`) |
| `OPENROUTER_API_KEY` | "Explain this match": rewords one result |
| `OPENROUTER_MODEL` | Model for the explanation (default `openrouter/auto`) |

### Scripts

| Command | What it does |
|---|---|
| `npm run dev` | Development server |
| `npm run build` | Production build |
| `npm start` | Serve the production build |
| `npm run lint` | ESLint |
| `npm test` | Rule tests, Node's built-in runner |

## How the AI is kept honest

The hackathon rule: work from evidence, cite fields, hand unclear cases to a person, never invent numbers, dates or matches, never present a guess as fact.

1. **Rules decide.** `src/lib/matcher.ts` makes every match. The AI cannot change one.
2. **The AI only words things.** `/api/explain` rewrites a result in plain English. `/api/ask` only turns a question into one value from a fixed list of seven kinds of help. It never sees names, addresses or phone numbers.
3. **Its output is checked.** `src/lib/aiGuard.ts` rejects invented numbers, unknown citations and promises, and the app falls back to the rule result.
4. **Unclear means a person.** Missing capacity, no shared unit, an unconfirmed offer or a possible duplicate are all handed to a coordinator, not guessed.

## Project layout

```
web/
├── public/
│   ├── data/            CSV data, the 11:30 update and the map placement
│   └── logo.svg
├── src/
│   ├── app/             Next.js App Router: page, layout, API routes
│   │   └── api/         /api/explain and /api/ask
│   ├── components/
│   │   ├── App.tsx      The whole screen: queue, details, Ask, People
│   │   ├── StreetMap.tsx   2D map
│   │   └── Map3D.tsx       3D map
│   └── lib/
│       ├── dataset.ts   CSV loader and the two snapshots
│       ├── matcher.ts   The match rules
│       ├── ask.ts       Ask: keywords and ranking
│       ├── diff.ts      What changed between snapshots
│       ├── mapgeo.ts    Map shapes and the fake GPS spot
│       └── aiGuard.ts   Checks AI text before it is shown
└── tests/               Rule tests on the real sample data
```

The data pack, scripts and the team log live one level up, in the repository root.

## Tests

```bash
npm test
```

33 checks run against the real sample pack and the 11:30 update: life-critical order, capacity, grid and generator rules, the outage-end rule, the Ask ranking and the AI guard. Results and manual checks are in [`../docs/TEST_RESULTS.md`](../docs/TEST_RESULTS.md).

## Tech

[Next.js](https://nextjs.org) 16 (App Router) · React 19 · TypeScript · Tailwind CSS 4 · [three.js](https://threejs.org) · [Lucide](https://lucide.dev) icons · Anthropic API · OpenStreetMap data

## Team

Built for the Burch SaaS Hackathon, Card 5. The web app is this folder; the Android app is built separately. Every decision and every AI-tool use is recorded in [`../WEB_LOG.md`](../WEB_LOG.md).
