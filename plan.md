# Implementation Plan: Journal Payee, Categorization Tags & Sequential Color Harmony

## 1. Executive Summary & Problem Analysis
1. **Payee Decoupling**: Keep the true merchant/shop as the payee instead of overwriting with group or friend names during a split.
2. **Payment App Selection in Add Records**: Enable payment app selection (Cash, GPay, PhonePe, Paytm, Amazon) in `RecordCashScreen`.
3. **Journal Badging Overhaul**: Show `Self` for personal expenses, `Individuals` for separate friends, and `Group` for connected circles.
4. **Card Info Screen Tagging & Interaction**:
   - Under payee name & UPI, show tag: `Self`, `Individuals`, or `Group - {groupname}`.
   - Clicking `Individuals` shows the names of all selected contacts.
   - For `Group`, show `Group - {groupname}` tag without cluttering individual member lists.
   - Payment app tag is displayed on the top right.
5. **Sequential Color Palette (Eliminate Purple and Yellow from Cards)**:
   - Yellow and Purple are reserved for primary action triggers (Scan QR FAB and Add FAB).
   - Sequential palette: Electric Blue, Deep Teal, Coral Crimson, Jade Mint, Royal Indigo, Ocean Cobalt.
   - Card Info screen carries the exact same color as its Journal card.

## 2. Component Modification Plan
- `app/src/main/java/com/example/ui/viewmodel/PayDexViewModel.kt`: Decouple payee from split group/individual labels; add sequential color helper.
- `app/src/main/java/com/example/ui/screens/RecordCashScreen.kt`: Add payment app selector carousel.
- `app/src/main/java/com/example/ui/screens/JournalScreen.kt`: Update card background colors to sequential palette; update badges to `Self`, `Individuals`, `Group`.
- `app/src/main/java/com/example/ui/screens/PaymentDetailScreen.kt`: Inherit card color; display payment app tag top-right; display `Self` / `Group - {groupname}` / clickable `Individuals` popup under payee info.
