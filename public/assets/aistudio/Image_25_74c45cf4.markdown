---
name: Vibrant Bento
colors:
  surface: '#131313'
  surface-dim: '#131313'
  surface-bright: '#3a3939'
  surface-container-lowest: '#0e0e0e'
  surface-container-low: '#1c1b1b'
  surface-container: '#201f1f'
  surface-container-high: '#2a2a2a'
  surface-container-highest: '#353534'
  on-surface: '#e5e2e1'
  on-surface-variant: '#cac4d7'
  inverse-surface: '#e5e2e1'
  inverse-on-surface: '#313030'
  outline: '#938ea0'
  outline-variant: '#484555'
  surface-tint: '#cabeff'
  primary: '#cabeff'
  on-primary: '#320099'
  primary-container: '#957cff'
  on-primary-container: '#2b0087'
  inverse-primary: '#623fda'
  secondary: '#96ccff'
  on-secondary: '#003353'
  secondary-container: '#2497e4'
  on-secondary-container: '#002c49'
  tertiary: '#ffb77a'
  on-tertiary: '#4c2700'
  tertiary-container: '#d27c21'
  on-tertiary-container: '#432100'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#e6deff'
  primary-fixed-dim: '#cabeff'
  on-primary-fixed: '#1d0061'
  on-primary-fixed-variant: '#491ec2'
  secondary-fixed: '#cee5ff'
  secondary-fixed-dim: '#96ccff'
  on-secondary-fixed: '#001d33'
  on-secondary-fixed-variant: '#004a76'
  tertiary-fixed: '#ffdcc2'
  tertiary-fixed-dim: '#ffb77a'
  on-tertiary-fixed: '#2e1500'
  on-tertiary-fixed-variant: '#6d3a00'
  background: '#131313'
  on-background: '#e5e2e1'
  surface-variant: '#353534'
  amber-owed: '#F5A623'
  green-settled: '#6DD400'
  orange-payment: '#E8521A'
  surface-white: '#FFFFFF'
typography:
  hero-stat:
    fontFamily: Hanken Grotesk
    fontSize: 48px
    fontWeight: '900'
    lineHeight: '1.1'
    letterSpacing: -0.02em
  hero-stat-mobile:
    fontFamily: Hanken Grotesk
    fontSize: 32px
    fontWeight: '900'
    lineHeight: '1.1'
    letterSpacing: -0.01em
  greeting:
    fontFamily: Hanken Grotesk
    fontSize: 26px
    fontWeight: '700'
    lineHeight: '1.2'
  app-title:
    fontFamily: Hanken Grotesk
    fontSize: 20px
    fontWeight: '700'
    lineHeight: '1.2'
  card-label:
    fontFamily: Hanken Grotesk
    fontSize: 14px
    fontWeight: '500'
    lineHeight: '1.4'
    letterSpacing: 0.01em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  base-unit: 4px
  card-gap: 12px
  container-margin: 20px
  card-padding: 24px
---

## Brand & Style

This design system is built for a high-impact, utility-focused financial experience. It leverages a **High-Contrast / Bold** aesthetic paired with **Bento Grid** principles to organize financial data into digestible, vibrant chunks. The brand personality is energetic, direct, and modern, aiming to evoke a sense of clarity and control over personal finances.

The visual language relies on pure black surfaces and saturated color blocks to create a deep sense of focus. It avoids traditional "financial" tropes like thin lines and corporate blues in favor of heavy typography and organic topographic textures, making the management of debt and payments feel more like a lifestyle activity than a chore.

## Colors

The palette is rooted in a **pure black (#0A0A0A) background** to maximize the luminance of the vibrant card colors. 

- **Primary Purple** is the core brand identifier, used for active states and "owed to you" status.
- **Semantic Accents** (Amber, Blue, Green, Orange) are assigned to specific financial categories to allow for instant color-coding recognition without reading text.
- **Foregrounds** use pure white for maximum legibility against the saturated backgrounds.
- **Topographic Textures** should be rendered using a stroke color that is a 10-15% lighter tint of the card's base hex code, ensuring the pattern is present but non-distracting.

## Typography

This design system uses **Hanken Grotesk** for its clean, geometric, and modern feel that balances technical precision with high-impact display weights.

- **Hero Stats:** Use Extra Bold or Black weights. These are the primary focal points of the UI.
- **Greetings:** Use a bold weight to establish a personal connection.
- **Labels:** Use Medium weight in smaller sizes for secondary information, ensuring they don't compete with the hero numbers.
- **All-Caps:** Avoid all-caps for labels to maintain a friendly, approachable tone; use sentence case instead.

## Layout & Spacing

The layout follows a **Fixed Bento Grid** model optimized for mobile viewport constraints.

- **Grid Logic:** A 2-column system is used. Cards are either "Half Width" (spanning 1 column) or "Full Width" (spanning 2 columns).
- **Gaps:** A strict 12px gutter is maintained between all cards to ensure the "bento" effect is visible without wasting excessive screen real estate.
- **Margins:** Screen edges have a 20px safe area.
- **Hierarchy:** The layout prioritizes "Owed to You" and "You Owe" at the top of the hierarchy, followed by aggregate status cards.

## Elevation & Depth

This system avoids traditional shadows for primary layout elements to maintain a clean, flat, and modern appearance.

- **Card Elevation:** Cards are flat solid fills with zero border or shadow. Depth is achieved through color contrast against the pure black background.
- **Floating Navigation:** The bottom navigation pill is the only element that uses elevation. It employs a **soft, diffused ambient shadow** (e.g., 20% opacity black, 16px blur) to separate it from the content scrolling beneath it.
- **Texture Depth:** Subtle topographic lines provide a 2.5D feel to the cards, creating a sense of "physical" surface without using skeuomorphic lighting.

## Shapes

The shape language is defined by large, friendly radii that contrast with the sharp, geometric layout of the grid.

- **Bento Cards:** Use a 24px (1.5rem) corner radius. This is a defining characteristic of the system.
- **Navigation Pill:** Fully rounded (capsule/pill shape) to distinguish it from the rectangular cards.
- **Icons:** Use a consistent 2px stroke weight or solid-fill with rounded terminals to match the card corners.

## Components

### Bento Cards
The primary container for data. Each card contains:
- **Icon:** Located in the top-left corner, 24x24dp.
- **Hero Number:** Large, center-aligned or left-aligned depending on layout.
- **Label:** Small text placed directly below the hero number.
- **Texture:** A topographic contour pattern positioned in the top-right or flowing across the card width.

### Floating Navigation Pill
A white background capsule floating near the bottom of the screen.
- **Width:** 70-80% of the screen width.
- **Icons:** 4 black icons with no text labels.
- **Active State:** The active icon is filled or tinted with the Primary Purple (#7B5CF5).

### Top Bar
A minimal header containing the app title on the left and utility icons (Bell, Avatar) on the right. It should be transparent and scroll-persistent.

### Icons
Use a glyph-based icon set (solid fills). Icons should be simple and high-contrast (White on colored cards, Black on the white navigation pill).