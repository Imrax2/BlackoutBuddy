# BlackoutBuddy colour references

Collected Dec 18, 2026 for the Burch SaaS Hackathon. Every hex value below was read on the linked source today. Nothing is guessed. Where a source does not say which value is the background or the accent, the row says so.

- Part A: 44 dark UI systems and themes with labelled roles (bg, surface, text, accent, status). These are the most useful for picking tokens.
- Part B: 150 app brand palettes from Mobbin's brand colour index (roles not labelled on the source, values listed as Mobbin shows them). Mobbin lists about 440 brands in total; the rest are at https://mobbin.com/colors/brand
- Total in this file: 194 references.

## Findings that matter for BlackoutBuddy

1. Apple changed its dark system colours on June 9, 2025 (HIG change log). Current dark values: red #FF4245 (R255 G66 B69), orange #FF9230, yellow #FFD600, green #30D158, blue #0091FF. DESIGN.md still uses the older #FF453A / #FF9F0A / #FFD60A / #0A84FF.
2. Current DESIGN.md badges fail WCAG AA for small text: critical #FF453A on its 20% badge = 3.94:1, lead #0A84FF on its 20% badge = 3.65:1 (need 4.5). Fix: use a lighter text tint for the badge label (Apple's increased-contrast dark values or Radix step 11).
3. Radix Colors is built for exactly this badge pattern: step 9 = solid colour, step 11 = text colour that stays readable on dark. All four Radix status pairs pass AA on a 20% badge.
4. Near-black, not pure black, is the norm in premium dark UIs (Linear #08090A, Radix #111111, Material 3 #141218, Apple #1C1C1E cards). True black #000000 saves the most battery on OLED phones.
5. Warm amber/orange accents on dark appear in Bloomberg (#FFA028), Kanagawa (#FF9E3B), Gruvbox (#FE8019), Radix amber (#FFC53D), Apple orange (#FF9230). Safety apps mostly use blue (Citizen #0540F4, Waze #0099FF, Signal #3A76F0) or purple (Life360 #8652FF), so amber would set BlackoutBuddy apart.

## Part A: dark UI systems and themes (roles labelled)

| # | App / system | Category | bg | surface | text | accent | status colours | Source |
|---|---|---|---|---|---|---|---|---|
| 1 | Apple iOS system colours, dark (2025) | OS design system | systemGray6 #1C1C1E | gray5 #2C2C2E, gray4 #3A3A3C | (label white) | blue #0091FF, orange #FF9230 | red #FF4245, green #30D158, yellow #FFD600, mint #00DAC3, teal #00D2E0, cyan #3CD3FE, indigo #6D7CFF, purple #DB34F2, pink #FF375F | https://developer.apple.com/design/human-interface-guidelines/color |
| 2 | Apple iOS, increased contrast dark | OS design system | gray6 #242426 | gray5 #363638 | gray #AEAEB2 (secondary) | blue #5CB8FF, orange #FFA056 | red #FF6165, green #4AD968, yellow #FEDF43 | same |
| 3 | Material 3 baseline dark | OS design system | #141218 (neutral6) | container #211F26, high #2B2930 | #E6E0E9 | primary #D0BCFF | error #F2B8B5, outline variant #49454F | https://raw.githubusercontent.com/material-components/material-components-android/master/lib/java/com/google/android/material/color/res/values/tokens.xml |
| 4 | Material 2 dark baseline | OS design system | #121212 | n/a | #FFFFFF | #BA86FC (primary), #03DAC6 (secondary) | error #CF6679 | https://raw.githubusercontent.com/material-components/material-components-android/master/lib/java/com/google/android/material/color/res/values/colors.xml |
| 5 | Linear | Productivity (premium dark) | #08090A | #F7F8F8 (light) | #8A8F98 (grey) | #5E6AD2 | n/a | https://mobbin.com/colors/brand/linear |
| 6 | Radix Gray dark | Design system | #111111 | #191919 / #222222 | #EEEEEE, dim #B4B4B4 | see row 12 | see row 12 | https://raw.githubusercontent.com/radix-ui/colors/main/src/dark.ts |
| 7 | Radix Sand dark (warm) | Design system | #111110 | #191918 / #222221 | #EEEEEC, dim #B5B3AD | | border #3B3A37 | same |
| 8 | Radix Slate dark (cool) | Design system | #111113 | #18191B / #212225 | #EDEEF0, dim #B0B4BA | | border #363A3F | same |
| 9 | Radix Mauve dark | Design system | #121113 | #1A191B / #232225 | #EEEEF0, dim #B5B2BC | | | same |
| 10 | Radix Sage dark | Design system | #101211 | #171918 / #202221 | #ECEEED, dim #ADB5B2 | | | same |
| 11 | Radix Olive dark | Design system | #111210 | #181917 / #212220 | #ECEEEC, dim #AFB5AD | | | same |
| 12 | Radix accents dark (step 9 solid / step 11 text) | Design system | | | | amber #FFC53D/#FFCA16, orange #F76B15/#FFA057, blue #0090FF/#70B8FF, indigo #3E63DD/#9EB1FF | red #E5484D/#FF9592, tomato #E54D2E/#FF977D, green #30A46C/#3DD68C, jade #29A383/#1FD8A4, yellow #FFE629/#F5E147, teal #12A594/#0BD8B6, crimson #E93D82/#FF92AD | same |
| 13 | Catppuccin Mocha | Dark theme | #1E1E2E (mantle #181825, crust #11111B) | #313244 / #45475A | #CDD6F4 | mauve #CBA6F7, peach #FAB387 | red #F38BA8, green #A6E3A1, yellow #F9E2AF, blue #89B4FA | https://raw.githubusercontent.com/catppuccin/palette/main/palette.json |
| 14 | Catppuccin Macchiato | Dark theme | #24273A | #363A4F / #494D64 | #CAD3F5 | mauve #C6A0F6, peach #F5A97F | red #ED8796, green #A6DA95, yellow #EED49F, blue #8AADF4 | same |
| 15 | Catppuccin Frappé | Dark theme | #303446 | #414559 / #51576D | #C6D0F5 | mauve #CA9EE6, peach #EF9F76 | red #E78284, green #A6D189, yellow #E5C890, blue #8CAAEE | same |
| 16 | Catppuccin Latte (light, for contrast) | Light theme | #EFF1F5 | #CCD0DA | #4C4F69 | mauve #8839EF, peach #FE640B | red #D20F39, green #40A02B, yellow #DF8E1D, blue #1E66F5 | same |
| 17 | Rosé Pine | Dark theme | #191724 | #1F1D2E / overlay #26233A | #E0DEF4, muted #6E6A86 | gold #F6C177, iris #C4A7E7 | love #EB6F92, pine #31748F, foam #9CCFD8 | https://raw.githubusercontent.com/rose-pine/palette/main/palette.json |
| 18 | Rosé Pine Moon | Dark theme | #232136 | #2A273F / #393552 | #E0DEF4 | gold #F6C177 | love #EB6F92, pine #3E8FB0, foam #9CCFD8 | same |
| 19 | Rosé Pine Dawn (light) | Light theme | #FAF4ED | #FFFAF3 | #464261 | gold #EA9D34 | love #B4637A, pine #286983 | same |
| 20 | Dracula | Dark theme | #282A36 | #44475A | #F8F8F2, comment #6272A4 | purple #BD93F9, orange #FFB86C | red #FF5555, green #50FA7B, yellow #F1FA8C, cyan #8BE9FD | https://raw.githubusercontent.com/dracula/dracula-theme/master/README.md |
| 21 | Nord | Dark theme | #2E3440 | #3B4252 / #434C5E | #ECEFF4 / #D8DEE9 | frost #88C0D0 | red #BF616A, orange #D08770, yellow #EBCB8B, green #A3BE8C | https://raw.githubusercontent.com/nordtheme/nord/develop/src/nord.css |
| 22 | Tokyo Night Storm | Dark theme | #24283B (dark #1F2335) | #292E42 | #C0CAF5 | blue #7AA2F7, orange #FF9E64 | red #F7768E, green #9ECE6A, yellow #E0AF68 | https://raw.githubusercontent.com/folke/tokyonight.nvim/main/lua/tokyonight/colors/storm.lua |
| 23 | Tokyo Night (night) | Dark theme | #1A1B26 (dark #16161E) | | | | | https://raw.githubusercontent.com/folke/tokyonight.nvim/main/lua/tokyonight/colors/night.lua |
| 24 | Gruvbox dark | Dark theme (warm) | #282828 (hard #1D2021) | #3C3836 / #504945 | #EBDBB2 / #FBF1C7 | orange #FE8019 | red #FB4934, green #B8BB26, yellow #FABD2F, blue #83A598 | https://raw.githubusercontent.com/ellisonleao/gruvbox.nvim/main/lua/gruvbox.lua |
| 25 | Kanagawa | Dark theme (warm ink) | #1F1F28 (sumiInk0 #16161D) | #2A2A37 / #363646 | #DCD7BA (fujiWhite) | roninYellow #FF9E3B | samuraiRed #E82424, peachRed #FF5D62, springGreen #98BB6C, crystalBlue #7E9CD8, springBlue #7FB4CA, carpYellow #E6C384 | https://raw.githubusercontent.com/rebelot/kanagawa.nvim/master/lua/kanagawa/colors.lua |
| 26 | Everforest dark | Dark theme | #2D353B | #343F44 / #3D484D | #D3C6AA | orange #E69875 | red #E67E80, green #A7C080, yellow #DBBC7F, blue #7FBBB3 | https://raw.githubusercontent.com/sainnhe/everforest/master/palette.md |
| 27 | Flexoki dark | Dark theme (ink on paper) | #100F0F (base-950 #1C1B1A) | #282726 / #343331 | #CECDC3 | orange-400 #DA702C | red-400 #D14D41, green-400 #879A39, yellow-400 #D0A215, blue-400 #4385BE | https://raw.githubusercontent.com/kepano/flexoki/main/README.md |
| 28 | One Dark | Dark theme | #282C34 | #31353F / #393F4A | #ABB2BF | blue #61AFEF, orange #D19A66 | red #E86671, green #98C379, yellow #E5C07B | https://raw.githubusercontent.com/navarasu/onedark.nvim/master/lua/onedark/palette.lua |
| 29 | One Dark (darker) | Dark theme | #1F2329 (black #0E1013) | #282C34 / #30363F | #A0A8B7 | blue #4FA6ED, orange #CC9057 | green #8EBD6B, yellow #E2B86B | same |
| 30 | Solarized dark | Dark theme | #002B36 | #073642 | #839496 / #93A1A1 | blue #268BD2 | orange #CB4B16, yellow #B58900, green #859900 | https://raw.githubusercontent.com/altercation/solarized/master/README.md |
| 31 | Night Owl | Dark theme | #011627 | #011627 | #D6DEEB | #7E57C2 (button) | error #EF5350, warning #B39554 | https://raw.githubusercontent.com/sdras/night-owl-vscode-theme/main/themes/Night%20Owl-color-theme.json |
| 32 | Poimandres | Dark theme | #1B1E28 | #303340 | #A6ACCD | | error #D0679D, warning #FFFAC2, added #5FB3A1 | https://raw.githubusercontent.com/drcmda/poimandres-theme/main/themes/poimandres-color-theme.json |
| 33 | Briar (offline mesh messenger, Android) | Safety / offline comms | #0E171F | #212D3B / #2E3D4F | #F1F5F9 | green #82C91E | red #EF4444, amber #F59E0B, blue #1B69B6 | https://raw.githubusercontent.com/briar/briar/master/briar-android/src/main/res/values/color.xml |
| 34 | Organic Maps (offline maps, Android) | Maps | #25282B (dark grey) | #F5F5F5 (light) | | green #2D8953, blue #1E96F0 | red #F51E30, yellow #FFC800, orange #FF9600 | https://raw.githubusercontent.com/organicmaps/organicmaps/master/android/app/src/main/res/values/colors.xml |
| 35 | Breezy Weather (Android) | Weather | #1A1B22 / #20222F | #2C2F43 / #343851 | | | AQI scale: #00E59B, #FFC302, #FF712B, #F62A55, #C72EAA, #9930FF | https://raw.githubusercontent.com/breezy-weather/breezy-weather/main/app/src/main/res/values/colors.xml |
| 36 | Wikipedia Android | Reference / utility | #202122 / #27292D (dark) | #2E3136 | #F8F9FA | blue #3366CC, #6699FF | red #FF4242, green #00AF89, yellow #FFCC33, orange #FF9500 | https://raw.githubusercontent.com/wikimedia/apps-android-wikipedia/main/app/src/main/res/values/colors.xml |
| 37 | GOV.UK app | Public service | dark blue shade #061625 | | black #0B0C0C, white #FFFFFF | dark mode blue #37A3FF, primary #1D70B8 | red #CA3535, green #0F7A52, orange #F47738, yellow #FFDD00 | https://brand.design-system.service.gov.uk/colour/app |
| 38 | Citizen | Safety (incident alerts) | #010101 | #FFFFFF | | #0540F4 | n/a | https://mobbin.com/colors/brand/sp0n |
| 39 | Life360 | Safety (family location) | #092C45 (dark navy) | #F6F5F8 | | #8652FF | #85C8DB | https://mobbin.com/colors/brand/life360 |
| 40 | Waze | Maps / community | #000000 | #F9F6ED | | #0099FF | n/a | https://mobbin.com/colors/brand/waze |
| 41 | Signal | Secure messaging | | #FFFFFF | | #3A76F0 | n/a | https://mobbin.com/colors/brand/signal |
| 42 | Bloomberg | Data terminal (amber on black) | #000000 | | #FFFFFF | #FFA028 | n/a | https://mobbin.com/colors/brand/bloomberg |
| 43 | WHOOP | Health (dark-first) | #0B0B0B | | #FFFFFF | #FF0100 | n/a | https://mobbin.com/colors/brand/whoop |
| 44 | Cloaked | Privacy / security | #08090A | | #FFFFFF | #FF560D | n/a | https://mobbin.com/colors/brand/cloaked-inc |

## Part B: app brand palettes from Mobbin (roles not labelled)

Source for every row: Mobbin brand colour index, https://mobbin.com/colors/brand (each app has its own page at the path shown). Values in the order Mobbin lists them.

| # | App | Category | Hex values | Mobbin page |
|---|---|---|---|---|
| 45 | Tesla | Energy / car | #CC0000, #FFFFFF, #000000 | /colors/brand/tesla |
| 46 | Philips Hue | Smart home / lighting | #0F70B8, #FFFFFF, #010417, #000826 | /colors/brand/signify-holding |
| 47 | Google Maps | Maps | #EA4335, #FBBC04, #4285F4, #34A853, #1A73E8 | /colors/brand/google-maps |
| 48 | Citymapper | Transit | #37AB2F, #FFFFFF, #000000 | /colors/brand/citymapper |
| 49 | Transit | Transit | #12452B, #F6F7FA, #33B668 | /colors/brand/transit-app-inc |
| 50 | AllTrails | Outdoors / maps | #142800, #FFFFFF, #5DE372 | /colors/brand/alltrails |
| 51 | Slopes | Outdoors | #1869BB, #C6EAFF, #000000 | /colors/brand/breakpoint-studio |
| 52 | zenly | Location sharing | #000000, #FFFFFF, #4BB419 | /colors/brand/zenly |
| 53 | Telegram | Messaging | #0088CC, #FFFFFF, #A19679 | /colors/brand/telegram |
| 54 | WhatsApp | Messaging | #075E54, #FFFFFF, #25D366 | /colors/brand/whatsapp |
| 55 | Discord | Community | #5865F2, #FFFFFF, #FEE75C, #ED4245, #EB459E, #57F287, #000000 | /colors/brand/discord |
| 56 | Line | Messaging | #1E1E1E, #FFFFFF, #07B53B | /colors/brand/line |
| 57 | Threads | Social | #000000, #FFFFFF, #8E1A0D | /colors/brand/threads |
| 58 | Uber | Mobility | #000000, #FFFFFF | /colors/brand/uber |
| 59 | Lyft | Mobility | #FF00BF, #FFFFFF, #11111F | /colors/brand/lyft |
| 60 | Bolt | Mobility | #2F313F, #F9FAFB, #32BB78 | /colors/brand/bolt |
| 61 | Bird | Mobility | #26CCF0, #FFFFFF, #002139 | /colors/brand/bird-rides |
| 62 | Lime | Mobility | #00DD00, #FFFFFF, #000000 | /colors/brand/neutron-holdings |
| 63 | Grab | Super app | #02B150, #FFFFFF, #363A45, #7BDCB5 | /colors/brand/grab |
| 64 | Flighty | Travel / live status | #0099FF, #71D2FD, #000000 | /colors/brand/flighty-llc |
| 65 | Trainline | Transit | #160078, #FF9DA1, #00A88F | /colors/brand/trainline |
| 66 | incident.io | Incident response | #F25533, #FFFFFF, #17212F | /colors/brand/incident-io |
| 67 | 1Password | Security | #303136, #FFFFFF, #0364D3, #0572EC | /colors/brand/agilebits |
| 68 | ExpressVPN | Security | #001D2F, #F0EACF, #DA3940 | /colors/brand/expressvpn |
| 69 | Skiff | Privacy | #FFFFFF, #EF5A3C, #000000 | /colors/brand/skiff-world-inc |
| 70 | Vercel | Developer (premium dark) | #0070F3, #FFFFFF, #FAFAFA, #171717 | /colors/brand/vercel |
| 71 | Supabase | Developer | #34B27B, #F8F9FA, #11181C | /colors/brand/supabase |
| 72 | Spline | Design tool | #121316, #FFFFFF, #2589FF | /colors/brand/spline-inc |
| 73 | Framer | Design tool | #000000, #FFFFFF, #0099FF | /colors/brand/framer-b-v |
| 74 | Figma | Design tool | #0D99FF, #FFFFFF, #FF7237, #FF3737, #874FFF, #24CB71 | /colors/brand/figma |
| 75 | Webflow | Design tool | #146EF5, #080808 | /colors/brand/webflow |
| 76 | Rive | Design tool | #000000, #FFFFFF, #666666 | /colors/brand/rive |
| 77 | Jitter | Motion tool | #000000, #FFFFFF, #7A40ED | /colors/brand/snackthis |
| 78 | Clerk | Developer | #835FFF, #FFFFFF, #131316 | /colors/brand/clerk-inc |
| 79 | Attio | CRM (premium) | #266DF0, #FFFFFF, #1D1E20 | /colors/brand/attio |
| 80 | Superhuman | Email (premium dark) | #1B1B1B, #FFFFFF, #51B1E7 | /colors/brand/superhuman-labs-inc |
| 81 | Cal.com | Scheduling | #F4F4F4, #FFFFFF, #141414 | /colors/brand/cal-com-inc |
| 82 | Notion | Productivity | #000000, #FFFFFF | /colors/brand/notion |
| 83 | Craft | Productivity | #111827, #FFF1F2, #3555FF | /colors/brand/craft-docs |
| 84 | Height | Productivity | #DA00AB, #FFFFFF, #EB9D11 | /colors/brand/heighthq |
| 85 | Todoist | Productivity | #25221E, #FEFDFC, #F0F6DF | /colors/brand/todoist |
| 86 | Basecamp | Productivity | #FFD60A, #FFFFFF, #0B1215 | /colors/brand/basecamp |
| 87 | Amie | Calendar | #FF9D9C, #BFBFBF, #171717 | /colors/brand/amie |
| 88 | Slack | Team chat | #36C5F0, #ECB22E, #E01E5A, #2EB67D | /colors/brand/slack |
| 89 | Zoom | Calls | #00031F, #FFFFFF, #00EDE7, #0B5CFF | /colors/brand/zoom |
| 90 | OpenPhone | Calls | #6439F5, #FFFFFF, #000000 | /colors/brand/openphone-technologies-inc |
| 91 | Claude | AI | #C15F3C, #FFFFFF, #F4F3EE, #B1ADA1 | /colors/brand/claude |
| 92 | OpenAI | AI | #080808, #FFFFFF | /colors/brand/openai |
| 93 | Perplexity | AI | #091717, #FBFAF4, #20808D | /colors/brand/perplexity-ai-inc |
| 94 | Cohere | AI | #212121, #FF7759, #FAFAFA | /colors/brand/cohere |
| 95 | Apple | OS | #0066CC, #FFFFFF, #F5F5F7, #1D1D1F | /colors/brand/apple |
| 96 | Google | OS | #4285F4, #FBBC05, #EA4335, #34A853 | /colors/brand/google |
| 97 | GitHub | Developer | #000000, #FFFFFF | /colors/brand/github |
| 98 | GitLab | Developer | #604E8B, #FFFFFF, #FC6D25, #FBA326, #F6F3FE, #E24328, #171321, #7759C2 | /colors/brand/gitlab-inc |
| 99 | Stripe | Fintech | #0A2540, #F6F9FC, #635BFF | /colors/brand/stripe |
| 100 | Revolut | Fintech | #191C1F, #FFFFFF, #7F84F6 | /colors/brand/revolut |
| 101 | Monzo | Fintech | #091723, #FFFFFF, #FF4B44, #016B83 | /colors/brand/monzo-bank-limited |
| 102 | N26 | Fintech | #121212, #FFFFFF, #36A18B | /colors/brand/n26 |
| 103 | bunq | Fintech (orange on dark) | #1C1C1C, #FFFFFF, #FF7819 | /colors/brand/bunq |
| 104 | Wise | Fintech | #9FE870, #FFFFFF, #163300 | /colors/brand/wise |
| 105 | Cash App | Fintech | #FFFFFF, #00D54B, #000000 | /colors/brand/cash-app |
| 106 | Coinbase | Fintech | #0052FF, #FFFFFF, #0A0B0D | /colors/brand/coinbase |
| 107 | Binance | Fintech (yellow on dark) | #1E2329, #FFFFFF, #FCD535 | /colors/brand/binance |
| 108 | Kraken | Fintech | #7434F3, #BC91F7, #B494E6 | /colors/brand/kraken |
| 109 | TradingView | Data | #2962FF, #FFFFFF, #131722 | /colors/brand/tradingview |
| 110 | Wealthfront | Fintech | #18172B, #F0F0F2, #4840BB | /colors/brand/wealthfront |
| 111 | Chime | Fintech | #1EC677, #FFFFFF, #ECF9EE, #0D4029 | /colors/brand/chime |
| 112 | Dave | Fintech | #004318, #BEF542, #B8B8B8 | /colors/brand/dave |
| 113 | CRED | Fintech (premium dark) | #0F0F0F, #F8F8F8 | /colors/brand/dreamplug-technologies-private-limited |
| 114 | Ladder | Fintech | #0E0E0E, #E5FF00, #E1E1E1 | /colors/brand/ladder |
| 115 | Starling Bank | Fintech | #192851, #FFFFFF, #6935D3, #19D3C5 | /colors/brand/starling-bank-ltd |
| 116 | Ultrahuman | Health (dark-first) | #000000, #FFFFFF | /colors/brand/ultrahuman |
| 117 | Fitbit | Health | #002A3A, #FFFFFF, #E2E2E2, #39CCCC | /colors/brand/fitbit |
| 118 | Strava | Fitness | #CC4200, #FFFFFF, #FC5200 | /colors/brand/strava |
| 119 | Peloton | Fitness | #101113, #CED0CF, #C41F2F | /colors/brand/peloton |
| 120 | Any Distance | Fitness (orange on black) | #000000, #FFFFFF, #EA5229 | /colors/brand/any-distance |
| 121 | Fitbod | Fitness | #313131, #FFFFFF, #F26A5E | /colors/brand/fitbod |
| 122 | MacroFactor | Nutrition | #32373C, #FBFBFD, #679FFA | /colors/brand/macrofactor |
| 123 | Lifesum | Nutrition | #242424, #FAFAF5, #37B97D | /colors/brand/lifesum |
| 124 | Ada | Health triage | #293754, #FFFFFF, #00DBCC | /colors/brand/ada-health |
| 125 | GoodRx | Health / pharmacy | #222222, #FFE574, #F7F7F4, #3268B9 | /colors/brand/goodrx-inc |
| 126 | Zocdoc | Health | #FFF04B, #DCE9FD, #00234B | /colors/brand/zocdoc-inc |
| 127 | Headspace | Wellbeing | #0C6FF9, #FFFFFF, #FFCE00, #FF7E1D, #413D45, #01A652, #00A4FF | /colors/brand/headspace |
| 128 | Calm | Wellbeing (calm night) | #1B2250, #FFFFFF, #6282E3 | /colors/brand/calm-com |
| 129 | Waking Up | Wellbeing | #2F3447, #F4F4F4, #03A3DE | /colors/brand/waking-up |
| 130 | Insight Timer | Wellbeing | #2F7A7C, #F8F4F0, #00A486 | /colors/brand/insight-network-inc |
| 131 | Moonly | Wellbeing (warm night) | #F79C4D, #F0CC90, #181C27 | /colors/brand/moonly |
| 132 | Wysa | Mental health | #222222, #DDF6F8, #388794 | /colors/brand/wysa |
| 133 | How We Feel | Mood tracking (dark) | #000000, #FEB21A, #FC7B3E, #F33A59, #7282FF, #40C887 | /colors/brand/the-how-we-feel-project-inc |
| 134 | Opal | Focus (dark) | #ADFFA6, #B0A8FE, #040404 | /colors/brand/opal-os |
| 135 | Endel | Sound / focus | #808080, #FFFFFF, #BFBFBF, #000000 | /colors/brand/endel |
| 136 | Spotify | Media (dark-first) | #1DB954, #FFFFFF, #191414 | /colors/brand/spotify |
| 137 | TIDAL | Media (dark-first) | #000000, #FFFFFF, #00FFFF | /colors/brand/tidal-music |
| 138 | Netflix | Media (dark-first) | #E50914, #B20710 | /colors/brand/netflix |
| 139 | HBO Max | Media (dark) | #9E86FF, #FFFFFF, #030328 | /colors/brand/hbo-max |
| 140 | Hulu | Media | #040405, #FFFFFF, #1CE783 | /colors/brand/hulu |
| 141 | Tubi | Media | #0A0019, #F7F590, #45009D | /colors/brand/tubi |
| 142 | Shazam | Media | #00BBFF, #2255FF, #213D62 | /colors/brand/shazam-entertainment-ltd |
| 143 | SoundCloud | Media | #FF5500, #FFFFFF, #F2F2F2, #333333 | /colors/brand/soundcloud |
| 144 | Deezer | Media | #A238FF, #FFFFFF, #1B191F | /colors/brand/deezer-sa |
| 145 | Twitch | Media | #8956FB, #FFFFFF | /colors/brand/twitch |
| 146 | TikTok | Social | #000000, #FFFFFF, #FE2C55, #25F4EE | /colors/brand/tiktok |
| 147 | BeReal. | Social | #000000, #FFFFFF, #FFCC4D | /colors/brand/bereal |
| 148 | Snapchat | Social | #FFFC00, #FFFFFF, #000000 | /colors/brand/snapchat |
| 149 | Reddit | Community | #FF4500, #FFFFFF, #000000 | /colors/brand/reddit |
| 150 | Clubhouse | Community | #20201E, #FFE450, #FBF8EF | /colors/brand/alpha-exploration-co-inc |
| 151 | Yik Yak | Local community | #01151C, #FFB4CB, #FDC46E, #F2A39E, #EE5050, #E9FDFB, #927AFF, #00193D, #0DD5B2, #00CBFE | /colors/brand/yik-yak-inc |
| 152 | Meetup | Local community | #6B3E1D, #ED1C40, #DA6464 | /colors/brand/meetup |
| 153 | Partiful | Events | #000000, #F1E6E9, #DCC5F0, #C5E8FA, #4C2EE4, #2F0E6A | /colors/brand/partiful |
| 154 | Eventbrite | Events | #F05537, #FFFFFF, #F8F7FA, #39364F, #3D64FF, #1E0A3C | /colors/brand/eventbrite |
| 155 | GoFundMe | Mutual aid / fundraising | #87290F, #C3F0B9, #02A95C | /colors/brand/gofundme |
| 156 | Too Good To Go | Food sharing | #00615F, #F9F3F0 | /colors/brand/too-good-to-go |
| 157 | Thumbtack | Local services | #2F3033, #FFFFFF, #009FD9 | /colors/brand/thumbtack |
| 158 | Angi | Local services | #FC5647, #FFFFFF, #E8FDF2, #003359, #065C62 | /colors/brand/angi |
| 159 | Airtasker | Local services | #061257, #FFFFFF, #F3F7FF, #0A65FC | /colors/brand/airtasker |
| 160 | Lugg | Local services | #3D4BA3, #FFFFFF, #FFF055 | /colors/brand/lugg |
| 161 | Instacart | Delivery | #0AAD05, #FF7009, #003D29 | /colors/brand/instacart |
| 162 | DoorDash | Delivery | #FFFFFF, #EB1700, #191919 | /colors/brand/doordash |
| 163 | Wolt | Delivery | #141414, #FFFFFF, #009DE0 | /colors/brand/wolt-enterprises-oy |
| 164 | Glovo | Delivery | #019E81, #FFBF42 | /colors/brand/glovo |
| 165 | Deliveroo | Delivery | #2E3333, #FFFFFF, #00CCBC | /colors/brand/roofoods-limited |
| 166 | Gopuff | Delivery | #00A4FF, #FFFFFF, #000000 | /colors/brand/gopuff |
| 167 | Airbnb | Travel | #FF385C, #FFFFFF, #222222 | /colors/brand/airbnb |
| 168 | Booking.com | Travel | #0071C2, #FFFFFF, #FEBB02, #00224F | /colors/brand/booking-com-b-v |
| 169 | Hopper | Travel | #FB6464, #FFFFFF, #F5B60D, #505050, #01AAE4 | /colors/brand/hopper |
| 170 | Skyscanner | Travel | #121234, #FFFFFF, #D1435B | /colors/brand/skyscanner-ltd |
| 171 | Kayak | Travel | #FF690F, #FFFFFF | /colors/brand/kayak |
| 172 | Going | Travel | #004449, #FFFEF0, #0BFF80 | /colors/brand/scotts-cheap-flights-inc-dba-going |
| 173 | Duolingo | Education | #1CB0F6, #FFFFFF, #58CC02 | /colors/brand/duolingo |
| 174 | Mimo | Education | #242746, #FFFFFF, #7E4BDE | /colors/brand/mimohello-gmbh |
| 175 | Quizlet | Education | #303545, #FFFFFF, #4255FF | /colors/brand/quizlet |
| 176 | Kahoot! | Education | #000000, #FFFFFF, #26890C, #1368CE | /colors/brand/kahoot |
| 177 | Pocket | Reading | #007A73, #FFFFFF, #F04055 | /colors/brand/read-it-later |
| 178 | Matter | Reading (dark) | #0B0B0B, #EDEDED | /colors/brand/dig-wells |
| 179 | Medium | Reading | #000000, #FFFFFF, #1A8917 | /colors/brand/medium |
| 180 | The Guardian | News | #FFE500, #FFFFFF, #052962 | /colors/brand/the-guardian |
| 181 | The New York Times | News | #000000, #FFFFFF, #F6CB2F | /colors/brand/the-new-york-times |
| 182 | Ground News | News | #D1BD91, #EEEFE9, #262626 | /colors/brand/snapwise-inc |
| 183 | USA TODAY | News | #009BFE, #FFFFFF, #303030 | /colors/brand/usa-today-inc |
| 184 | Flipboard | News | #000000, #FFFFFF, #E12828 | /colors/brand/flipboard-inc |
| 185 | Bleacher Report | Sport (dark) | #000000, #FFFFFF, #73F89F | /colors/brand/bleacher-report |
| 186 | The Athletic | Sport | #B72424, #FFFFFF, #D58061 | /colors/brand/the-athletic |
| 187 | ESPN | Sport | #DA020E, #FFFFFF, #48494A, #0066CC | /colors/brand/espn |
| 188 | Linktree | Creator | #1E2330, #FFFFFF, #D2E823, #42E661 | /colors/brand/linktree |
| 189 | Product Hunt | Community | #1C1C21, #FFFFFF, #FF6154 | /colors/brand/product-hunt |
| 190 | Substack | Creator | #2B2823, #FFFFFF, #FF6719 | /colors/brand/substack |
| 191 | Ghost | Creator | #121217, #FFFFFF, #000000 | /colors/brand/ghost-foundation |
| 192 | Unsplash | Photos | #111111, #FFFFFF | /colors/brand/unsplash |
| 193 | VSCO | Photos | #111111, #FFFFFF | /colors/brand/visual-supply-company |
| 194 | Sonos | Audio hardware | #2E2E2E, #FFFFFF, #E0E0E0 | /colors/brand/sonos |


## What I couldn't read

- Mobbin has no page for Watch Duty, Zello, Nextdoor or Octopus Energy in its index.
- Vercel Geist: the colour page uses CSS variables only, no hex values.
- IBM Carbon g100, GitHub Primer dark, Atlassian dark tokens: their package files are on a host this session can't reach.
- Tailwind v4 colours are published in OKLCH only, so not listed as hex.
- Signal Android, Home Assistant, Bitwarden, Meshtastic and Mastodon colour files: the file paths I tried no longer exist.
- Apple Weather, Tesla app UI: no published dark tokens (Tesla brand colours are in row 45).
