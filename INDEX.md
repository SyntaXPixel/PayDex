# PayDex — Android Codebase Architecture & Developer Navigation Index

> **Authoritative Architectural Index**: This document is the definitive guide for developers and AI pair-programming agents working on the PayDex codebase. Consult this index before modifying, refactoring, or adding files to preserve architectural patterns, unidirectional data flow (UDF), and database integrity.

---

## 1. Tech Stack & Environment Baseline

| Category | Technology / Standard | Usage in PayDex |
| :--- | :--- | :--- |
| **Language** | Kotlin 2.0+ | Coroutines, StateFlow, sealed types, immutability |
| **UI Framework** | Jetpack Compose (Material 3) | 100% declarative UI, Single-Activity architecture, edge-to-edge |
| **Architecture** | MVVM + Unidirectional Data Flow | Central `PayDexViewModel` managing screen states, drafts, and overlays |
| **Persistence** | Room Database v3 (`AppDatabase`) | Offline-first SSOT, reactive SQLite Flows, automatic fallback migration |
| **Camera & QR** | CameraX (Core, Camera2, Lifecycle, View) | Live camera QR code scanning and image file analyzer |
| **Payment Hand-Off** | Android Intent (`upi://pay`) | Hand-off to external UPI apps (GPay, PhonePe, Paytm, Amazon, etc.) |
| **Image Loading** | Coil (`coil.compose.AsyncImage`) | Digital receipt photos and payment app logos |
| **Design System** | Custom Dark Bento Aesthetic | Hanken Grotesk font, topographic contour textures, high-contrast pills |
| **Build System** | Gradle (Kotlin DSL) | Version catalog in `gradle/libs.versions.toml`, local debug keystore |

---

## 2. Architecture & Layering Overview

PayDex enforces a clean, reactive architecture with **Unidirectional Data Flow (UDF)** and a **Single-Activity Jetpack Compose** structure:

```
+-------------------------------------------------------------------------------+
|                       SINGLE ACTIVITY (MainActivity.kt)                       |
|   enableEdgeToEdge() -> MyApplicationTheme -> ScreenState Switcher + Modals   |
+-------------------------------------------------------------------------------+
                                       |
                                       v
+-------------------------------------------------------------------------------+
|                              PRESENTATION LAYER                               |
|                                                                               |
|   Composable Screens (HomeScreen, EnterAmountScreen, JournalScreen, etc.)     |
|   Floating Navigation (FloatingNavPill, FloatingScanQrButton)                 |
|                               ^                               |               |
|                      UiState / Flows                 User Actions / Events    |
|                               |                               v               |
|                   PayDexViewModel (Central State Machine)                     |
+-------------------------------------------------------------------------------+
                                       |
                     Calls suspend methods & observes Flows
                                       v
+-------------------------------------------------------------------------------+
|                                  DATA LAYER                                   |
|                                                                               |
|   PayDexRepository (Single Source of Truth & Business Logic)                  |
|     |-> Initial Data Seeding (populateInitialDataIfEmpty)                     |
|     |-> User Profile Preferences (SharedPreferences / in-memory StateFlow)    |
|                                                                               |
|   AppDatabase (Room Database v3, fallbackToDestructiveMigration)              |
|     |-> TransactionDao (Reactive Room DAO emitting Kotlin Flows)              |
|     |-> Entities: TransactionEntity, SplitShareEntity, ContactEntity, Group   |
+-------------------------------------------------------------------------------+
```

---

## 3. Codebase Directory & File Map

All source code resides under `app/src/main/java/com/example/`.

```
app/src/main/java/com/example/
|
|-- MainActivity.kt                     # Single Activity host, edge-to-edge root, modal overlay dispatcher
|
|-- data/
|   |-- dao/
|   |   `-- TransactionDao.kt           # Room DAO (CRUD, Flows, settlement updates, split queries)
|   |-- db/
|   |   `-- AppDatabase.kt              # Room Database (v3, entities, fallbackToDestructiveMigration)
|   |-- model/
|   |   `-- TransactionModel.kt         # Database Entities + Domain models (UserProfile, ContactItem, etc.)
|   `-- repository/
|       `-- PayDexRepository.kt         # SSOT Repository (seed data, DAO access, user profile storage)
|
|-- ui/
|   |-- components/
|   |   |-- FloatingNavPill.kt          # 4-tab floating white nav capsule + FloatingScanQrButton
|   |   |-- ThemedProfileAvatar.kt      # Default unknown silhouette avatar (Icons.Filled.Person)
|   |   `-- TextureModifiers.kt         # Custom topographic contour and dot grid Canvas shaders
|   |
|   |-- screens/
|   |   |-- HomeScreen.kt               # Bento ledger summaries, Recent Journal, Profile trigger
|   |   |-- EnterAmountScreen.kt        # Pay & Index screen (centered 58sp amount, 9 categories, context)
|   |   |-- UpiHandOffDialog.kt         # Minimalist success dialog (amount, merchant, Home & Delete icons)
|   |   |-- JournalScreen.kt            # Donut spend breakdown, category filter chips, activity feed
|   |   |-- PaymentDetailScreen.kt      # Detailed transaction inspection, receipt modal, voice memo, edit
|   |   |-- BentoLedgerScreen.kt        # Expanded ledger drill-down (Owed to You, You Owe, Pending, Settled)
|   |   |-- PeopleScreen.kt             # Contacts list with balance indicators, Add Individual FAB
|   |   |-- PersonDetailScreen.kt       # Single person history, net balance, settle up, WhatsApp triggers
|   |   |-- GroupsScreen.kt             # Group expense ledgers (Flatmates, Goa Trip, etc.), Create FAB
|   |   |-- GroupDetailScreen.kt        # Group split history, member balance overview
|   |   |-- ScannerScreen.kt            # CameraX live QR scanner, Torch toggle, image picker
|   |   |-- SelectIndividualsScreen.kt  # Contact multi-selector for bill splitting
|   |   |-- SelectGroupScreen.kt        # Group selector for group-based split flows
|   |   |-- SplitPaymentScreen.kt       # Split calculation engine (Equal, Manual, Percent)
|   |   |-- SplitBreakdownScreen.kt     # Per-participant split debt summary & settlement actions
|   |   |-- EditTransactionSheet.kt     # Bottom sheet modal for editing transaction fields
|   |   `-- OverlayModals.kt            # Modals (ProfileSettings, Notifications, SwitchPayee, Receipt)
|   |
|   |-- theme/
|   |   |-- Color.kt                    # Brand palette: BrandPurple (#957CFF), BrandBlue (#2B9BE8), BrandYellow (#F5A623), BrandGreen (#6CD404), BrandRed (#E8521A), BrandViolet (#1A39E8), NavPillWhite (#F4F4F9), PureBlack
|   |   |-- Theme.kt                    # MyApplicationTheme Material3 Dark ColorScheme
|   |   `-- Type.kt                     # Hanken Grotesk typography hierarchy
|   |
|   `-- viewmodel/
|       `-- PayDexViewModel.kt          # Unified ViewModel managing ScreenState, DraftPayment, StateFlows
```

---

## 4. Detailed Screen-by-Screen Reference

### 1. HomeScreen (`HomeScreen.kt`)
- **Header**: App title "PayDex" and user profile avatar (`ThemedProfileAvatar`, unknown silhouette). Clicking opens `ProfileSettingsSheet`.
- **Greeting**: "Hello, [User Name]" with context subtext.
- **Bento Summary Cards**:
  - `Owed to You` (`AmberOwed` / Purple, shows total receivable amount)
  - `You Owe` (`OrangePayment`, shows total payable debt)
  - `Pending Dues` (`SecondaryBlue`, count of unsettled items)
  - `Settled` (`GreenSettled`, count and amount settled)
  - *Clicking any card* sets `activeBentoType` and navigates to `ScreenState.BENTO_LEDGER`.
- **Recent Journal Feed**: Shows the 3 most recent transactions with default silhouette icon, merchant name, timestamp, and amount. Clicking an item navigates to `ScreenState.PAYMENT_DETAIL`. "View All" navigates to `ScreenState.JOURNAL`.
- **Overlays**:
  - `FloatingScanQrButton` (bottom right above nav pill, opens `SCANNER`)
  - `FloatingNavPill` (4 tabs: Home, Journal, People, Groups) with `.navigationBarsPadding()`

### 2. EnterAmountScreen (`EnterAmountScreen.kt`)
- **Header**: Back button, "Pay & Index" title.
- **Receiver Card**: Amber card with payee name and UPI ID. Clickable to open `SwitchPayeeSheet` to quickly change the payee.
- **Amount Input**:
  - Centered horizontally with intrinsic measurement (`Modifier.width(IntrinsicSize.Min)`).
  - Font size: `58.sp` bold (`HankenGrotesk`).
  - Text auto-centers as digits are typed or deleted.
- **Split Trigger Button**: Toggles split mode or opens `SplitSelectModal`.
- **Category Icon Selector** (9 items, icon-first with concise 1-word labels):
  - `Food` (`Icons.Filled.Restaurant`)
  - `Coffee` (`Icons.Filled.LocalCafe`)
  - `Cab` (`Icons.Filled.DirectionsCar`)
  - `Shop` (`Icons.Filled.ShoppingBag`)
  - `Grocery` (`Icons.Filled.ShoppingCart`)
  - `Bills` (`Icons.Filled.Bolt`)
  - `Rent` (`Icons.Filled.Home`)
  - `Movies` (`Icons.Filled.ConfirmationNumber`)
  - `Others` (`Icons.Filled.MoreHoriz`)
- **Context Capture**:
  - Optional note input pill.
  - Voice memo recorder card (tap to record, live timer, tap to stop/play, close icon to delete).
  - Add Pic card (system photo picker to attach a physical or digital receipt photo).
- **Payment App Carousel**:
  - Select hand-off app: `GPay`, `PhonePe`, `Paytm`, `Amazon`, `Cash`, or custom via `+` button.
- **Sticky Pay CTA**: "Pay via [App]" or "Index Cash" with proceed arrow. Executes payment and indexes transaction into Room.

### 3. PaymentSuccessDialog (`UpiHandOffDialog.kt`)
- **Trigger**: Displayed automatically when `showPaymentSuccess` is true.
- **Minimalist Spec**:
  - Large indexed amount (`₹...` in `54.sp`).
  - Merchant name (`20.sp`).
  - **Home icon button** (`Icons.Filled.Home`): Calls `viewModel.dismissPaymentSuccessToHome()`.
  - **Delete icon button** (`Icons.Filled.Delete`): Calls `viewModel.deleteIndexedTransactionFromSuccess()` (deletes transaction from DB and returns to Home).
  - *No descriptions, no extra metadata cards, no secondary buttons*.

### 4. JournalScreen (`JournalScreen.kt`)
- **Visual Spend Breakdown**: Interactive circular donut chart dividing monthly spend by Rent, Dinner, Shopping, Utilities.
- **Category Filter Chips**: Toggles filter between All, Rent, Dinner, Shopping, Utilities.
- **Transaction Cards**: Displays payment app badge, amount, payee, date/time, category, and context tags.
- **Overlays**: Record Cash FAB (bottom-left) and `FloatingNavPill`.

### 5. PaymentDetailScreen (`PaymentDetailScreen.kt`)
- Deep transaction inspection view.
- Top bar with back button, edit icon (opens `EditTransactionSheet`), and delete button (opens confirmation).
- Hero amount card, payee name, UPI ID, timestamp, payment app, and category.
- Minimal voice note player directly below date & time with interactive slider, play/pause toggle, and live timer ("0:02 - 0:38").
- Bento row: Food / Drink & Location with `#F4F4F9` background and `#957CFF` purple icon.
- Live frequency card in `#2B9BE8` blue ("1 time this month").
- Split Insight card with `#F5A623` yellow border and accents.
- Attached receipt thumbnail (`AsyncImage`) with tap-to-pick or full-screen `ReceiptViewerModal` preview, replace, and delete actions.
- Settlement status toggle.

### 6. PeopleScreen (`PeopleScreen.kt`) & PersonDetailScreen (`PersonDetailScreen.kt`)
- **PeopleScreen**:
  - Balance indicator banner (Owes You vs You Owe).
  - Search filter by name, UPI ID, or phone.
  - Contact rows with **default unknown silhouette avatars** (`Icons.Filled.Person`), name, UPI, and net balance.
  - Add Individual FAB (opens `AddIndividualSheet`) and `FloatingNavPill`.
- **PersonDetailScreen**:
  - Contact header with unknown silhouette avatar.
  - Net balance card with action buttons: Settle Up, Remind via WhatsApp, and Call.
  - Detailed transaction history involving this contact.

### 7. GroupsScreen (`GroupsScreen.kt`) & GroupDetailScreen (`GroupDetailScreen.kt`)
- **GroupsScreen**:
  - List of active group expense ledgers (Flatmates, Goa Trip, etc.).
  - Overlapping member bubbles with **unknown silhouette avatars** (`Icons.Filled.Person`).
  - Net group balance card.
  - Create Group Action Button (opens `CreateGroupSheet`) and `FloatingNavPill`.
- **GroupDetailScreen**:
  - Group debt matrix (who owes whom).
  - Settle group debts button.
  - Group split transactions list.

### 8. ScannerScreen (`ScannerScreen.kt`)
- CameraX live camera viewfinder.
- Torch toggle button and gallery image selector.
- Automatic parser for `upi://pay?pa=...&pn=...&am=...`.
- Instantly populates `DraftPayment` and navigates to `ENTER_AMOUNT`.

### 9. Split Flows (`SplitPaymentScreen.kt`, `SplitBreakdownScreen.kt`)
- Split calculation engine supporting 3 modes:
  - `EQUAL`: Divides total amount equally among participants.
  - `MANUAL`: Allows typing exact rupee amounts per participant.
  - `PERCENT`: Allows specifying percentage split shares.
- Per-participant settlement toggles and debt recovery tracking.

### 10. Modals & Overlays (`OverlayModals.kt`, `EditTransactionSheet.kt`)
- `ProfileSettingsSheet`: Name, personal UPI ID, and default UPI hand-off app.
- `NotificationsCenterSheet`: Live center for pending receivables and payables.
- `SwitchPayeeSheet`: Quick contact picker to swap the receiver in the active draft.
- `ReceiptPreviewModal`: Full-screen zoomable view of attached receipt photos.
- `EditTransactionSheet`: Form to edit any existing transaction's details.

---

## 5. Navigation & State Machine

### Navigation: Single-Activity `ScreenState`
Instead of Navigation Compose URL strings, PayDex uses an in-memory `ScreenState` enum driven by `PayDexViewModel`:

```kotlin
enum class ScreenState {
    HOME,
    BENTO_LEDGER,
    SCANNER,
    ENTER_AMOUNT,
    PEOPLE,
    PERSON_DETAIL,
    GROUPS,
    GROUP_DETAIL,
    SELECT_GROUP,
    SELECT_INDIVIDUALS,
    SPLIT_PAYMENT,
    JOURNAL,
    PAYMENT_DETAIL,
    SPLIT_BREAKDOWN
}
```

- Navigate forward: `viewModel.navigateTo(ScreenState.XYZ)`
- Navigate back: `viewModel.navigateBack()` (maintains an in-memory navigation stack)

---

## 6. Key ViewModel State & Method Dictionary

The central state machine is `PayDexViewModel` (`com.example.ui.viewmodel.PayDexViewModel`):

### Core StateFlows
- `currentScreen: StateFlow<ScreenState>` — Active screen.
- `draftPayment: StateFlow<DraftPayment>` — Active payment draft being prepared.
- `userProfile: StateFlow<UserProfile>` — Current user's name, UPI ID, default app.
- `transactions: StateFlow<List<TransactionEntity>>` — Live reactive Room transactions.
- `contacts: StateFlow<List<ContactItem>>` — Live contacts list.
- `groups: StateFlow<List<GroupItem>>` — Live groups list.
- `selectedTransaction: StateFlow<TransactionEntity?>` — Currently selected transaction.
- `selectedPerson: StateFlow<ContactItem?>` — Currently selected contact.
- `selectedGroup: StateFlow<GroupItem?>` — Currently selected group.
- `pendingCount: StateFlow<Int>` — Total number of unsettled dues.
- `activeCategoryFilter: StateFlow<String?>` — Active filter category on Journal.

### Key Action Methods
- `updateDraftAmount(amountText: String)` — Updates amount input in draft.
- `updateDraftCategory(category: String)` — Sets selected category.
- `toggleVoiceNote()` — Starts/stops live voice note recording.
- `attachReceipt(uri: String)` — Attaches photo URI to draft.
- `selectPaymentApp(app: String)` — Selects target payment app (`GPay`, `PhonePe`, `Paytm`, `Cash`).
- `executePayment(context: Context)` — Launches external UPI app via Intent and saves transaction to Room.
- `fireUpiIntent(...)` — Builds `upi://pay?pa=...&pn=...` and launches Android Intent.
- `dismissPaymentSuccessToHome()` — Closes success dialog, clears draft, and returns to Home.
- `deleteIndexedTransactionFromSuccess()` — Deletes newly indexed transaction from DB, clears draft, and returns to Home.
- `settleIndividualDebt(txId: String)` — Marks a debt as settled in Room.
- `addOrUpdateContact(name, upiId, phone, colorHex)` — Persists contact in Room.

---

## 7. Data Persistence & Contracts

### Room Database (`AppDatabase.kt`)
- Current Version: **3**
- Auto-destructive fallback is enabled (`.fallbackToDestructiveMigration()`).
- Initial data is seeded via `PayDexRepository.populateInitialDataIfEmpty()`.

### Entity Schemas

#### `TransactionEntity` (`transactions` table)
| Column | Type | Description |
| :--- | :--- | :--- |
| `id` | `String` (PK) | Unique ID (e.g. `tx_1729...`) |
| `title` | `String` | Transaction title or note snippet |
| `payeeName` | `String` | Merchant or person name |
| `payeeUpiId` | `String` | Receiver's UPI ID (`merchant@upi`) |
| `amount` | `Double` | Transaction amount in INR |
| `timestamp` | `Long` | Epoch milliseconds |
| `paymentApp` | `String` | `GPay`, `PhonePe`, `Paytm`, `Cash`, etc. |
| `category` | `String` | `Food & Drink`, `Coffee`, `Transport`, `Others`, etc. |
| `location` | `String` | Merchant location string |
| `note` | `String` | User context note |
| `hasVoiceNote` | `Boolean` | True if voice memo attached |
| `voiceNoteDurationSec` | `Int` | Voice memo duration in seconds |
| `receiptUri` | `String?` | Content/file URI of attached receipt image |
| `transactionType` | `String` | `SOLO`, `SPLIT`, `PENDING` |
| `isOwedToUser` | `Boolean` | True if money is owed to user |
| `isSettled` | `Boolean` | True if settled |
| `groupId` | `String?` | Associated group ID if split |

#### `SplitShareEntity` (`split_shares` table)
| Column | Type | Description |
| :--- | :--- | :--- |
| `id` | `Long` (PK, Auto) | Unique share ID |
| `transactionId` | `String` (FK) | References `transactions.id` |
| `participantId` | `String` | Contact ID or `"you"` |
| `participantName` | `String` | Contact name |
| `participantUpiId` | `String` | Contact UPI ID |
| `participantAvatarUrl` | `String?` | Profile avatar (null for default silhouette) |
| `shareAmount` | `Double` | Individual's share of the bill |
| `isSettled` | `Boolean` | True if participant paid |
| `isCurrentUser` | `Boolean` | True if this share belongs to the app user |

#### `ContactEntity` (`contacts` table)
| Column | Type | Description |
| :--- | :--- | :--- |
| `id` | `String` (PK) | Contact ID (`c1`, `c2`, `c_...`) |
| `name` | `String` | Person's display name |
| `upiId` | `String` | Formatted UPI ID |
| `phone` | `String` | Phone number |
| `avatarUrl` | `String?` | Set to `null` to use default silhouette |
| `colorHex` | `String` | Accent color hex string |

#### `GroupEntity` (`groups` table)
| Column | Type | Description |
| :--- | :--- | :--- |
| `id` | `String` (PK) | Group ID (`g1`, `g2`, `g_...`) |
| `name` | `String` | Group name (e.g. `Flatmates`) |
| `memberIdsCsv` | `String` | Comma-separated list of contact IDs |
| `colorHex` | `String` | Group accent color |

---

## 8. UPI Intent Hand-Off Protocol

When the user taps "Pay via [App]" in `EnterAmountScreen`, PayDex creates a standard UPI deep-link URI:

```
upi://pay?pa=<payeeUpiId>&pn=<payeeName>&am=<amount>&cu=INR&tn=<note>
```

Package targeting:
- **GPay**: `com.google.android.apps.nbu.paisa.user`
- **PhonePe**: `com.phonepe.app`
- **Paytm**: `net.one97.paytm`
- **Amazon**: `in.amazon.mShop.android.shopping`
- **Fallback**: If the specific app package is not installed, triggers the system generic UPI application chooser.

---

## 9. Design System & Theme Tokens

### Color Palette (`Color.kt`)
- `PureBlack = Color(0xFF000000)` — Primary background
- `SurfaceDark = Color(0xFF121212)` — Card & sheet background
- `SurfaceContainer = Color(0xFF1E1E1E)` — Neutral container
- `SurfaceContainerHigh = Color(0xFF282828)` — Elevated cards & icon containers
- `SurfaceContainerLow = Color(0xFF181818)` — Low elevation container
- `PrimaryPurple = Color(0xFF7B5CF5)` — Primary brand accent
- `PrimaryPurpleLight = Color(0xFFB39DDB)` — Secondary purple accent
- `AmberOwed = Color(0xFFFFA000)` — Owed to you / Receiver card accent
- `OrangePayment = Color(0xFFE64A19)` — Payment accent / You Owe
- `GreenSettled = Color(0xFF4CAF50)` — Settled status & pay button accent
- `ErrorColor = Color(0xFFFFB4AB)` — Delete action & recording indicator
- `SecondaryBlue = Color(0xFF1E88E5)` — Pending dues accent
- `SurfaceWhite = Color(0xFFFFFFFF)` — Pure white text & nav pill background

### Typography (`Type.kt`)
- Font Family: **Hanken Grotesk**
- Hierarchy:
  - Amount displays: `54.sp` – `58.sp` Black
  - Headline titles: `20.sp` – `24.sp` Black/Bold
  - Body text: `14.sp` – `16.sp` Medium/Bold
  - Labels & Chips: `10.sp` – `12.sp` Bold

---

## 10. Project Conventions & UI Rules

1. **Terminal Aesthetic Law**:
   - Clean standard ASCII and Markdown only.
   - Never output raw unicode box-drawing characters (vertical pipes, tree branches) that trigger font rendering glitches in terminals.

2. **Icon-First & Minimal Text Rule**:
   - Prioritize icon-only or icon + minimal text.
   - Keep button and chip labels as short as possible (prefer concise 1-word labels like `Food`, `Cab`, `Bills`, `Others`, `Home`, `Delete`).

3. **Edge-to-Edge & Navigation Insets**:
   - `enableEdgeToEdge()` is active in `MainActivity`.
   - Floating components placed at the bottom (`FloatingNavPill`, `FloatingScanQrButton`, FABs) **must include** `.navigationBarsPadding()` to avoid being clipped by the system gesture handle.
   - Scrollable containers must include bottom padding (`.padding(bottom = 120.dp)`).

4. **Profile & Avatar Standard**:
   - **Zero AI face photos**.
   - All avatars use the default unknown silhouette icon (`Icons.Filled.Person`) on a themed/container background (`SurfaceContainerHigh` or `ThemedProfileAvatar`).

5. **Payment Success Dialog Standard**:
   - Keep the success dialog minimalist:
     - Prominent amount (`₹...` in `54.sp`)
     - Merchant name
     - One **Home icon button** (`Icons.Filled.Home`)
     - One **Delete icon button** (`Icons.Filled.Delete`)

---

## 11. Developer Playbook (Recipes for Common Tasks)

### Recipe A: Adding a New Category to Pay & Index
1. In `EnterAmountScreen.kt`, add the category item to `categoryOptions`:
   ```kotlin
   Triple("Gym & Fitness", Icons.Filled.FitnessCenter, "Gym")
   ```
2. In `JournalScreen.kt`, add the icon mapping in `categoryIcon` when statement.
3. Keep the label 1 word (`Gym`) to respect the minimal text rule.

### Recipe B: Adding a Database Column
1. Update `@Entity` class in `data/model/TransactionModel.kt` with a default value.
2. Increment `version` by 1 in `data/db/AppDatabase.kt`.
3. Update DAO queries in `TransactionDao.kt` if the column is indexed/queried.
4. Run `./gradlew compileDebugKotlin` to verify Room code generation.

### Recipe C: Adding a New Screen
1. Add new enum value to `ScreenState` in `data/viewmodel/PayDexViewModel.kt`.
2. Create screen Composable in `ui/screens/[Name]Screen.kt`.
3. In `MainActivity.kt`, add `ScreenState.NEW_SCREEN -> NewScreen(viewModel = viewModel)`.
4. Ensure the root container of the screen handles `statusBarsPadding()` and `navigationBarsPadding()`.

---

## 12. Fast Build & Deployment Cheat Sheet

Always use absolute path for ADB on this machine:
`/Users/ajinkyadeore/Library/Android/sdk/platform-tools/adb`

```bash
# 1. Compile Kotlin and verify schemas
./gradlew compileDebugKotlin

# 2. Assemble Debug APK
./gradlew assembleDebug

# 3. Check connected physical device
/Users/ajinkyadeore/Library/Android/sdk/platform-tools/adb devices

# 4. Install APK directly to device via USB
/Users/ajinkyadeore/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk

# 5. Launch PayDex on device
/Users/ajinkyadeore/Library/Android/sdk/platform-tools/adb shell am start -n com.aistudio.paydex.vbrntb/com.example.MainActivity

# 6. Stream crash logs (if debugging)
/Users/ajinkyadeore/Library/Android/sdk/platform-tools/adb logcat -d -s "AndroidRuntime:E"

# 7. Capture screen verification screenshot
/Users/ajinkyadeore/Library/Android/sdk/platform-tools/adb shell screencap -p /sdcard/screen.png && /Users/ajinkyadeore/Library/Android/sdk/platform-tools/adb pull /sdcard/screen.png /tmp/screen.png
```
