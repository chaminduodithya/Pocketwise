# DESIGN.md — Pocketwise in the Muse style

A design system for Pocketwise based on the look and feel of the Muse mobile
app: calm, warm, roomy and confident. Big plain type, white cards floating on
warm paper, one strong blue for action, one yellow reserved for "this needs
you", and almost no borders or shadows. Everything else stays quiet so the
numbers can speak.

This is a style guide inspired by that look, written for Pocketwise screens.
It is not an official Muse specification.

## 1. Principles

1. **Calm first.** One thing per card, generous white space, no visual noise.
   A money app should lower stress, not raise it.
2. **Numbers are the hero.** Balance, spend and savings get the biggest type
   on screen. Labels are small and muted.
3. **Flat, not bordered.** Cards separate from the background by colour
   (white on warm paper), not by outlines or drop shadows.
4. **One loud thing per screen.** Blue means "tap me / selected". Yellow
   means "needs your attention". Never both shouting at once.
5. **Plain language.** "Left to spend this month", not "Remaining budget
   allocation". Dates written as dates ("20 December"), never "today-ish".
6. **Thumb-first.** Primary actions sit at the bottom, reachable one-handed.
   Touch targets are at least 48dp.

## 2. Colour tokens

### Light mode (default)

| Token | Value | Use |
|---|---|---|
| `bg` | `#F3F2EC` | Warm paper app background |
| `surface` | `#FFFFFF` | Cards, sheets, bottom bar |
| `surface-muted` | `#ECEAE1` | Inset areas, tracks, disabled fills |
| `ink` | `#1D211A` | Primary text, big numbers |
| `muted` | `#5D6457` | Secondary text, labels, captions |
| `faint` | `#9AA08F` | Placeholders, chevrons, inactive icons |
| `primary` | `#2F55E6` | Primary buttons, selected tab, links, progress |
| `primary-soft` | `#E3E9FD` | Selected chip fill, icon tile tint |
| `attention` | `#F8E27A` | "Needs you" banner only |
| `attention-ink` | `#4A3F00` | Text on the yellow banner |
| `positive` | `#1E7A46` | Income, saved, under budget |
| `positive-soft` | `#E2F2E7` | Income pill / icon tile |
| `negative` | `#C0392B` | Overspend, overdue, delete |
| `negative-soft` | `#FBE9E6` | Expense pill / icon tile |
| `divider` | `#E6E4DA` | Hairlines inside cards only |

Category tints (icon tiles, chart slices) — soft fill + saturated icon:

| Category | Fill | Icon |
|---|---|---|
| Food | `#FDEBD8` | `#D97A16` |
| Transport | `#E3E9FD` | `#2F55E6` |
| Bills & reloads | `#E8E4FB` | `#6C4FD8` |
| Shopping | `#FBE3EE` | `#C2437E` |
| Entertainment | `#FFF3C4` | `#B8860B` |
| Health | `#E2F2E7` | `#1E7A46` |
| Other | `#ECEAE1` | `#5D6457` |

### Dark mode

| Token | Value |
|---|---|
| `bg` | `#141613` |
| `surface` | `#1F221E` |
| `surface-muted` | `#2A2E28` |
| `ink` | `#F2F1EA` |
| `muted` | `#A8AD9E` |
| `faint` | `#6E7466` |
| `primary` | `#7D9BFF` |
| `primary-soft` | `#26315C` |
| `attention` | `#F8E27A` (unchanged, with `attention-ink` text) |
| `positive` | `#4CC38A` |
| `negative` | `#FF8A7A` |
| `divider` | `#2E332C` |

Rule: never hard-code white or black in components. Always use tokens, so
dark mode is a token swap, not a redesign.

## 3. Typography

System font stack (Roboto on Android, SF on iOS). No display fonts; the
personality comes from size and space, not letterforms.

| Style | Size / line height | Weight | Use |
|---|---|---|---|
| Display | 34 / 40 | 700 | Balance on Home |
| Title | 24 / 30 | 700 | Screen titles ("December") |
| Heading | 18 / 24 | 600 | Card titles |
| Body | 15 / 22 | 400 | Default text, list rows |
| Body strong | 15 / 22 | 600 | Amounts in rows, button labels |
| Caption | 13 / 18 | 400 | Dates, secondary info (muted) |
| Label | 12 / 16 | 600, uppercase, +0.6 tracking | Section labels ("LEFT TO SPEND") |

- Money always uses tabular figures so digits line up in lists.
- Amounts: `LKR 20,742.87` in detail views; `Rs. 20,743` rounded in summary
  cards is acceptable if consistent. Pick one and never mix on a screen.
- Expenses show a minus sign (`−LKR 4,205.00`), income a plus. Colour is a
  bonus, never the only signal.

## 4. Spacing, shape, elevation

- Spacing scale: 4, 8, 12, 16, 20, 24, 32, 40. Screen side padding: 20.
  Card internal padding: 20. Gap between cards: 16.
- Corner radius: cards 26, buttons and chips fully round (pill), icon tiles
  14, bottom sheets 28 (top corners), inputs 16.
- Elevation: none. No shadows, no card borders. The only shadow allowed is
  a soft one under the bottom bar / floating action button so it reads as
  floating above scrolling content:
  `0 8px 24px rgba(29, 33, 26, 0.12)`.
- Dividers: hairlines (`divider` token) only *inside* a card, between rows,
  inset to align with row text. Never between cards.

## 5. Layout pattern (every screen)

```
┌─────────────────────────────┐
│  December            (⚙)    │  ← quiet top bar: title left,
│  everything about your      │    one icon button right
│  money this month           │
│                             │
│  ┌───────────────────────┐  │
│  │  hero card            │  │  ← white card, radius 26
│  └───────────────────────┘  │
│  ┌───────────────────────┐  │
│  │  next card            │  │
│  └───────────────────────┘  │
│                             │
│  [ pill action bar ]        │  ← primary action, bottom
│  ⌂    ⇄    ◔    ▤    ⚙     │  ← bottom tab bar, max 5 tabs
└─────────────────────────────┘
```

- Background is always `bg` (warm paper). Content scrolls; top bar and
  bottom bar stay put.
- Intro block: date or month as Title, one muted line under it explaining
  the screen in plain words.
- Bottom tab bar: white `surface`, 5 tabs max (Home, Activity, Budget,
  Reports, Settings). Selected tab: `primary` icon + label; others `faint`.
  No indicator pill behind the icon — colour alone marks selection.

## 6. Components

### Hero balance card
White card. Label ("BALANCE"), Display-size amount, then a muted line with
context ("after Keells, 20 December"). Optional row of two mini-stats
(income / spent) split by a hairline.

### Attention banner
Full-width `attention` yellow card, radius 26, `attention-ink` text.
One line of what's wrong + a white pill button ("Review"). Use only for
genuinely urgent things: over budget, a bill due, uncategorised entries
piling up. If everything is fine, the banner simply doesn't exist.

### List row (transaction)
Inside a white card, rows separated by hairlines:
- Left: 44dp category icon tile (soft tint, radius 14, line icon).
- Middle: merchant/name (Body), category · date (Caption, muted).
- Right: amount (Body strong, tabular), status pill under it if needed.
- Chevron (`faint`) only if the row opens a detail screen.

### Pills and chips
- Status pill: soft fill + saturated text, 12px semibold, fully round,
  padding 4×10. E.g. income = `positive-soft`/`positive`.
- Filter chips: unselected = `surface` with muted text; selected =
  `ink` fill with white text (or `primary-soft` with `primary` text).
  One row, horizontally scrollable, counts included ("All · 42").

### Buttons
- Primary: `primary` fill, white text, pill, height 52, Body strong.
  One per screen.
- Secondary: `surface` fill, `ink` text, pill. On the yellow banner,
  secondary becomes white fill.
- Destructive: text-only in `negative`, never a filled red button except
  in a confirmation sheet.
- Pressed state: scale to 0.98 + slight darken. No ripple fireworks.

### Progress (budget)
Track `surface-muted`, fill `primary`, height 8, fully round. Over 100%:
fill turns `negative` and the caption says by how much. Always pair the bar
with words: "LKR 11,257 left of LKR 32,000".

### Add-transaction bar
Instead of a floating "+" circle, use a composer-style pill bar above the
tab bar: white, radius full, placeholder "Add an expense…", with a round
`primary` "+" button at the right end. Tapping opens the entry sheet.
This is the signature Muse-style touch: adding money feels like sending a
message.

### Bottom sheet (add / edit transaction)
White, top radius 28, drag handle centred. Amount first, huge and centred
(Display size), then category chips, then note/date rows, then a primary
pill button pinned at the bottom ("Save expense"). Expense/income toggle is
a two-segment pill control at the top; switching flips the amount colour
and the button label.

### Inputs
`surface-muted` fill, radius 16, no border. Focus state: 2px `primary`
ring. Labels above fields in Caption muted, never floating labels.

### Empty states
Centred muted line + one friendly sentence, no illustrations needed:
"No expenses yet this month. Enjoy it while it lasts."

### Search
Round icon button top-right expands into a pill search field
("Find a transaction…"). Results replace the list in place.

## 7. Pocketwise screens

### Home
- Intro: month Title + "everything about your money this month".
- Attention banner only if over budget or entries need review.
- Hero balance card.
- "Left to spend" card: big amount, progress bar against the month's
  spending budget, caption with per-day figure ("about LKR 1,000 a day").
- 50/30/20 card: three rows (Needs / Wants / Savings), each with target,
  actual and a slim progress bar.
- Recent activity card: last 5 transactions, "See all" link in `primary`.

### Activity
- Filter chips: All / Expenses / Income / by category.
- Transactions grouped by day inside cards; day label above each card
  ("Sunday, 20 December") in Label style.
- Search pill at top.

### Budget
- One card per 50/30/20 bucket with progress and remaining amount.
- Category breakdown card: rows with tinted icon tiles, amount and a
  share-of-spend bar.

### Reports
- Month switcher as chips.
- Summary card: income, spend, saved, savings rate as a big percentage.
- Simple bar chart for spend by week: bars in `primary`, current week
  full opacity, past weeks 40%. No gridlines, value labels on top.

### Settings
- Card groups of rows, no section titles (or Label-style titles above
  cards). Row: icon tile, label, value in muted, chevron.
- Toggles: `primary` when on, `surface-muted` when off.

## 8. Motion

- Screen transitions: gentle slide/fade, 240ms, ease-out.
- Sheets: slide up 300ms with a slight spring; drag to dismiss.
- Numbers counting up on Home: 600ms, only on first load, never on every
  return to the tab.
- Nothing bounces, spins or pulses. Calm is the brand.

## 9. Accessibility

- Text contrast at least 4.5:1 (`muted` on `bg` passes; `faint` is for
  decoration only, never essential text).
- Touch targets ≥ 48dp; row height at least 64dp.
- Colour never carries meaning alone: +/− signs, labels and icons back it up.
- Respect system font scaling; layouts must survive 130% text size.
- Dark mode follows the system setting, with a manual override in Settings.

## 10. Do / Don't

**Do**
- White cards on warm paper, radius 26, padding 20.
- One blue action and at most one yellow banner per screen.
- Big numbers, small muted labels, plain words.
- Pill buttons and chips everywhere.

**Don't**
- Borders or shadows on cards.
- Gradients, glassmorphism, neon, or more than two accent colours on a screen.
- Emoji as UI icons — use a line-icon set (e.g. Lucide / Material Symbols
  outlined) at 22dp, 1.8px stroke.
- Tiny grey text for important amounts.
- Red for ordinary expenses (red means problem; expenses are just ink
  with a minus sign).

## 11. Tokens (copy-paste)

```css
:root {
  --bg: #F3F2EC;
  --surface: #FFFFFF;
  --surface-muted: #ECEAE1;
  --ink: #1D211A;
  --muted: #5D6457;
  --faint: #9AA08F;
  --primary: #2F55E6;
  --primary-soft: #E3E9FD;
  --attention: #F8E27A;
  --attention-ink: #4A3F00;
  --positive: #1E7A46;
  --positive-soft: #E2F2E7;
  --negative: #C0392B;
  --negative-soft: #FBE9E6;
  --divider: #E6E4DA;

  --radius-card: 26px;
  --radius-tile: 14px;
  --radius-sheet: 28px;
  --radius-input: 16px;
  --screen-padding: 20px;
  --card-padding: 20px;
  --card-gap: 16px;
}
```

Kotlin / Jetpack Compose: see `PocketwiseTheme.kt` — a `PocketColors`
token set exposed through a `CompositionLocal`, mapped onto Material 3
`colorScheme`, `Typography` (tabular figures for money) and `Shapes`
(cards 26dp, pills fully round), plus ready-made `PocketCard`,
`AttentionBanner`, `PrimaryPillButton`, `BudgetProgress`,
`TransactionRow` and `AddExpenseBar` composables. Dark mode is a token
swap via `isSystemInDarkTheme()`.
