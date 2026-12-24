# PayDex Minimalist Workflow & UI Plan

## Overview
Streamline PayDex into a clean, intuitive, low-friction UPI tracking and group split index:
- **Core payment workflow**: Scan QR -> Enter Amount -> Tap Category Icon -> Split with People or Group (with per-member toggle) -> Pay -> Auto-logged to Journal.
- **People Tab**: Clean cards showing only Avatar, Name, and `+ ₹750` (green) or `- ₹750` (red). No button clutter on the card; tap to open details.
- **Groups Tab**: Simple presets of saved contacts. Group cards show members and allow adding/removing members without unnecessary complexity.
- **Journal Tab**: Chronological feed displaying payments with tags for groups and included individuals.
- **Themed Profile Icon**: Replaces any photo/AI placeholder with a clean, themed silhouette profile avatar.

---

## User Journey & Architecture Details

### 1. Payment & Split Flow
- **QR Scanner & Enter Amount**:
  - Scan QR code or pick contact.
  - Enter amount in large, bold typography.
  - **Category Icon Selector**: Replaces bulky text buttons with a clean row of minimal icons (e.g., Food 🍔, Coffee ☕, Transport 🚕, Shopping 🛍️, Utilities 💡, Groceries 🛒, Entertainment 🎬).
- **Split with Group Member Toggling**:
  - When selecting a Group for splitting, all members of that group are pre-selected by default.
  - Individual checkboxes allow deselecting any member (e.g. deselecting one colleague who wasn't present at the office dinner).
  - Tapping **Pay** indexes the split into Room and fires the UPI intent.

### 2. Streamlined People Tab
- **Card Design**:
  - Left: Clean contact avatar / photo or initial.
  - Center: Contact Name and UPI ID subtitle.
  - Right: Clean balance badge:
    - `+ ₹750` in vibrant Green if they owe you.
    - `- ₹750` in Red/Amber if you owe them.
    - Subtle gray indicator if fully settled (`₹0`).
  - Removed clutter (inline Pay / Split / Nudge buttons removed from the card face).
- **Sort / Filter Bar**:
  - Quick filter pills at the top: `All`, `Owes You (+)` (shows only positive balances), `You Owe (-)` (shows only negative balances).
- **Card Tap Action**:
  - Tapping any person's card opens their full detail view (ledger history, settle all, and contact options).
- **Add Person**:
  - Minimal sheet: Name, UPI ID, and optional avatar / theme color.

### 3. Lightweight Groups Tab
- Groups function purely as **fast presets** of saved contacts for split transactions.
- Group Card displays:
  - Group theme icon/color and Group Name.
  - Member count and avatar stack.
- Actions:
  - Tap card to view members list, add or remove members from saved contacts, or edit/delete group.
  - Quick **Split with Group** action that launches the payment flow with this group preset.

### 4. Rich Journal & Group Tagging
- Each journal item shows:
  - Payee name, amount, category icon, and date/time.
  - If it was a split transaction: a chip showing the Group name (e.g., `Flat 201`) or the list of tagged individuals (`with Amit, Priya`).
  - Tap item to view split breakdown and payment details.

### 5. Themed Silhouette Profile Avatar
- Replaces any static AI photo or placeholder with a clean Material vector silhouette icon inside a themed container that matches the app's dark-and-accent palette.
- Applied consistently across Top Bars, Home header, and Journal header.

---

## Verification Plan
1. **Compilation Check**: Run `compile_applet` to verify clean build without warnings.
2. **Workflow Test**:
   - Test QR scan -> Enter Amount -> Category Icon -> Split with Group -> Deselect 1 member -> Pay.
   - Verify entry appears in Journal with group tag and correct member split.
   - Check People tab: cards show only Avatar, Name, and `+ ₹...` / `- ₹...` with balance filter pills.
   - Check Groups tab: cards show members and allow adding/removing members cleanly.
   - Check themed profile avatar across all headers.
