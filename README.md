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

| Step | Description | Status |
| :--- | :--- | :---: |
| **Step 1: Setup & Data Layer** | Project setup, Room DB entity (`MealEntry`), DAO, and Enums (`MeatType`, `Portion`, `MealPeriod`) with gram/CO2e values. | ✅ Done |
| **Step 2: Quick Entry Screen** | Compose screen with date/period picker (Today, Yesterday, DatePicker + Lunch/Dinner), meat chips, real-time CO2e preview, and saving. | ✅ Done |
| **Step 3: History & Edition** | Feed of past logged meals with full edition (change date, lunch/dinner period, portion, meat type) and deletion. | ✅ Done |
| **Step 4: Meal Reminders** | Configurable local notifications at regular meal times (12:00 lunch and 20:00 dinner) via WorkManager and permission handling. | ✅ Done |
| **Step 5: Trends & Analytics** | Visual charts and statistics (7-day, 30-day, and full-year overview with monthly averages and clickable month drill-down into daily view in grams vs kg CO2e). | ✅ Done |

---

## 🚀 Getting Started

1. Clone or open the repository in **Android Studio**.
2. Sync the project with Gradle files.
3. Run on a connected Android device or emulator.
