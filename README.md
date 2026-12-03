# Meat Pulse 🥩🌱

**Meat Pulse** is a lightweight Android application designed to track meat consumption easily and assess its environmental footprint in grams and carbon equivalent (kg CO2e).

---

## 📱 Screenshots

<div align="center">
  <img src="Screenshot_20261127-234114.png" width="22%" alt="Quick Entry Screen" />
  <img src="Screenshot_20261127-234122.png" width="22%" alt="History Screen" />
  <img src="Screenshot_20261127-234144.png" width="22%" alt="Trends & Analytics" />
  <img src="Screenshot_20261127-234221.png" width="22%" alt="Settings & Reminders" />
</div>

---

## 🎯 Purpose

Transitioning towards more sustainable or balanced eating habits starts with awareness. Most tracking apps are overly detailed and tedious to use every day. **Meat Pulse** focuses on speed and simplicity:
- Fast logging with rough portions (Small / Medium / Large).
- Basic meat categorization (Red, White, None).
- Meal-based logging: date selection (Today, Yesterday, Calendar picker) and period (**Lunch / Dinner**), rather than exact timestamps.
- Optional meal note / description (e.g., "Roast chicken, lasagna...").
- Direct conversion into estimated grams and CO2 emissions.
- Past entry edition to fix omissions, change date/period, or delete meals.
- Meal-time reminders so you never forget to log.

---

## 🛠️ Tech Stack

- **Platform:** Android (Min SDK 29, Target SDK 37)
- **Language:** Kotlin 2.2
- **UI:** Jetpack Compose & Material 3 (including M3 DatePicker & NavigationBar)
- **Local Storage:** Room Database (SQLite) + Flow / Coroutines
- **Architecture:** MVVM (Model-View-ViewModel)

---

## 🗺️ Roadmap & Progress

### Phase 1: Initial MVP (Completed)

| Step | Description | Status |
| :--- | :--- | :---: |
| **Step 1: Setup & Data Layer** | Project setup, Room DB entity (`MealEntry`), DAO, and Enums (`MeatType`, `Portion`, `MealPeriod`) with gram/CO2e values. | ✅ Done |
| **Step 2: Quick Entry Screen** | Compose screen with date/period picker (Today, Yesterday, DatePicker + Lunch/Dinner), meat chips, real-time CO2e preview, and saving. | ✅ Done |
| **Step 3: History & Edition** | Feed of past logged meals with full edition (change date, lunch/dinner period, portion, meat type) and deletion. | ✅ Done |
| **Step 4: Meal Reminders** | Configurable local notifications at regular meal times (12:00 lunch and 20:00 dinner) via WorkManager and permission handling. | ✅ Done |
| **Step 5: Trends & Analytics** | Visual charts and statistics (7-day, 30-day, and full-year overview with monthly averages and clickable month drill-down into daily view in grams vs kg CO2e). | ✅ Done |

---

### Phase 2: UX Improvements & Customization (Completed)

| Step | Title | Description | Status |
| :--- | :--- | :--- | :---: |
| **Step 2.1** | **Reverse-Chronological Order Fix** | Display dinner above lunch for the same day in the history feed (strict reverse-chronological order). | ✅ Done |
| **Step 2.2** | **Missing Meal Detection (Red Cards)** | Detect unlogged meals (lunch or dinner) for past days in history and display a red alert card with a quick-fill action. | ✅ Done |
| **Step 2.3** | **Full Settings Menu (Gear Icon)** | Replace the "Reminders" (⏰) bottom bar tab with a "Settings" (⚙️) tab housing alarms and configuration sections. | ✅ Done |
| **Step 2.4** | **Custom Portions & CO2e Factors** | Allow users to configure weights (g) for small/medium/large portions and CO2e ratios (kg CO2e/kg) for white and red meat. | ✅ Done |
| **Step 2.5** | **Help Tooltips & Source Links** | Add a help icon (?) next to each setting opening an explanatory dialog with a clickable link to the official source. | ✅ Done |
| **Step 2.6** | **Monthly Average Imputation** | Option in settings to automatically fill forgotten/unlogged meals with the 30-day rolling average in trend calculations. | ✅ Done |
| **Step 2.7** | **Custom Notification Sound ("Yum Yum")** | Added custom `yumyum.mp3` notification sound, enable/disable toggle, instant test button, and author attribution (Larakaa on Freesound). | ✅ Done |

---

### Phase 3: New Features & Internationalization (Completed)

| Step | Title | Description | Status |
| :--- | :--- | :--- | :---: |
| **Step 3.1** | **Adjustable Notification Volume** | Add a volume slider in settings to control the custom notification sound volume directly from the app. | ✅ Done |
| **Step 3.2** | **Chart Axes & Units** | Clearly display X and Y axes and units (`g` or `kg CO2e` with min/mid/max labels, and dates/days on X) on trend charts. | ✅ Done |
| **Step 3.3** | **Daily Bar Click Details** | Allow tapping any bar on the daily trend chart to select that day and display its logged meals below. | ✅ Done |
| **Step 3.4** | **Journal Export & Import (JSON/CSV)** | Export the full meal history to a shareable file (for PC or another phone) and import an existing backup file. | ✅ Done |
| **Step 3.5** | **Meat-Free Streaks** | Display consecutive days without red meat and without white meat, days since last intake, and all-time personal records. | ✅ Done |
| **Step 3.6** | ~~**Fish Category (`FISH`)**~~ | ~~Add fish as a dedicated category (customizable portions, ~5 kg CO2e/kg factor, charts, and streaks integration).~~ Merged into White Meat / Fish labels instead. | ❌ Cancelled |
| **Step 3.7** | **String Externalization & English (i18n)** | Extract all UI strings into `res/values/strings.xml` (FR) and `res/values-en/strings.xml` (EN) with an in-app language switcher. | ✅ Done |

---

## 🎵 Credits & Attributions

- Notification Sound: *"503492__larakaa__yumyum"* by [Larakaa on Freesound](https://freesound.org/people/Larakaa/sounds/503492/) (Creative Commons License).

---

## 🚀 Getting Started

1. Clone or open the repository in **Android Studio**.
2. Sync the project with Gradle files.
3. Run on a connected Android device or emulator.
