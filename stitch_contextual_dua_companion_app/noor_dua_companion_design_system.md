---
name: "Noor — Dua Companion Design System"
description: "A calm, editorial, context-first mobile design system for everyday Islamic supplications in Bangladesh."
---

## Overview

Noor is a quiet, dependable daily companion for Muslims in Bangladesh. Instead of burying Duas inside dense text lists or ornate decorative frames, the interface pairs calm editorial typography with generous alabaster surfaces, deep cobalt-lapis anchors, and warm coral accents. Every screen prioritizes immediate readability—clear Arabic script, crisp transliteration, and natural English/Bangla meaning—surfacing the right supplication for the moment without friction.

## Colors

The palette pairs a clean alabaster ground with deep cobalt-lapis (`primary` / `primary-container`) for focal time-of-day moments and primary actions, and warm coral (`secondary`) for gentle highlights, bookmarks, and active indicators.

- **Primary & Primary Container:** Deep cobalt-lapis anchors the Time-of-Day Hero Card, primary buttons, and active navigation states.
- **Secondary:** Warm coral-terracotta marks bookmarked Duas, time-of-day badges, and subtle interactive accents.
- **Surfaces & Outlines:** Crisp alabaster (`surface`) and pure white (`surface-container-lowest`) cards separated by 1px hairline `outline-variant` borders create calm visual hierarchy without heavy shadows.

```yaml
colors:
  light:
    primary: "#00376C"
    on-primary: "#FFFFFF"
    primary-container: "#1D4E89"
    on-primary-container: "#9AC1FF"
    secondary: "#A73918"
    on-secondary: "#FFFFFF"
    secondary-container: "#FFDBD1"
    on-secondary-container: "#601500"
    tertiary: "#562C00"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#FFDCC2"
    on-tertiary-container: "#4D2700"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F8F9FA"
    on-background: "#191C1D"
    surface: "#F8F9FA"
    surface-dim: "#D9DADB"
    surface-bright: "#FFFFFF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F3F4F5"
    surface-container: "#EDEEEF"
    surface-container-high: "#E7E8E9"
    surface-container-highest: "#E1E3E4"
    on-surface: "#191C1D"
    surface-variant: "#DFE2EE"
    on-surface-variant: "#424750"
    outline: "#737781"
    outline-variant: "#C3C6D1"
    inverse-surface: "#2E3132"
    inverse-on-surface: "#F0F1F2"
    inverse-primary: "#A7C8FF"
  dark:
    primary: "#A7C8FF"
    on-primary: "#003060"
    primary-container: "#1D4E89"
    on-primary-container: "#9AC1FF"
    secondary: "#FFB5A0"
    on-secondary: "#601500"
    secondary-container: "#8A2403"
    on-secondary-container: "#FFA085"
    tertiary: "#FFB77C"
    on-tertiary: "#4D2700"
    tertiary-container: "#773F00"
    on-tertiary-container: "#FDAD69"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#111415"
    on-background: "#E1E3E4"
    surface: "#111415"
    surface-dim: "#111415"
    surface-bright: "#373A3B"
    surface-container-lowest: "#0C0F10"
    surface-container-low: "#191C1D"
    surface-container: "#1D2021"
    surface-container-high: "#282A2B"
    surface-container-highest: "#323536"
    on-surface: "#E1E3E4"
    surface-variant: "#424750"
    on-surface-variant: "#C3C6D1"
    outline: "#8D919B"
    outline-variant: "#424750"
    inverse-surface: "#E1E3E4"
    inverse-on-surface: "#2E3132"
    inverse-primary: "#325F9B"
```

## Typography

A three-family editorial pairing: **Instrument Serif** brings calm, literary warmth to screen greetings and hero titles; **Instrument Sans** keeps navigation, search, chips, and translations crisp and scannable; **Noto Naskh Arabic** renders Arabic supplications with balanced vowel marks and generous line height.

```yaml
typography:
  display-lg:
    fontFamily: "Instrument Serif"
    fontSize: 40px
    fontWeight: 400
    lineHeight: 44px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Instrument Serif"
    fontSize: 30px
    fontWeight: 400
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Instrument Serif"
    fontSize: 28px
    fontWeight: 400
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Instrument Sans"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.15px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.3px
  arabic-lg:
    fontFamily: "Noto Naskh Arabic"
    fontSize: 26px
    fontWeight: 500
    lineHeight: 44px
    letterSpacing: 0px
  arabic-md:
    fontFamily: "Noto Naskh Arabic"
    fontSize: 20px
    fontWeight: 500
    lineHeight: 34px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first **Fluid Grid** (390px viewport) with 20px horizontal page margins and a calm, spacious 24px vertical section rhythm. Cards use generous 20px internal padding so Arabic script and translations breathe without crowding.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 20px
  section: 24px
  page-margin: 20px
```

## Elevation & Depth

Flat tonal surfaces paired with crisp 1px `outline-variant` hairline borders. Avoid heavy drop shadows; reserve subtle elevation only for the Floating Action Button and sticky bottom navigation bar. Media-backed activity banners use a bottom dark scrim gradient so white text remains effortlessly legible over photography.

## Shapes

Generous rounded corners create an inviting, tactile feel: `24px` (`xl`) for the Time-of-Day Hero Card and Activity Banners, `16px` (`lg`) for secondary cards and inputs, `12px` (`md`) for filter chips and badges, and `9999px` (`full`) for the Floating Action Button and pill toggles.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion is gentle and unhurried. Interactive taps land smoothly in 120ms, while screen transitions and card expansions decelerate naturally over 240ms. Respect `prefers-reduced-motion` and animate only `transform`, `opacity`, and color.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

Warm, respectful, and plain-spoken. Headings use sentence case with concise, everyday phrasing tailored to Bangladesh (e.g., "Good evening", "Travelling & Commute", "Eating & Meals"). Action labels use clear verbs ("Add Dua", "Customize Cards", "Read full Dua"). Keep card copy concise—title, Dua count, and a single contextual preview—while reserving full transliteration and notes for the Detail View.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Searchbar** → `@components/searchbar.html` — `searchbar-standard`, `searchbar-with-suggestions`
