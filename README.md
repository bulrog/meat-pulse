# Meat Pulse 🥩🌱

**Meat Pulse** is a lightweight Android application designed to track meat consumption easily and assess its environmental footprint in grams and carbon equivalent (kg CO2e).

---

## 🎯 Purpose

Transitioning towards more sustainable or balanced eating habits starts with awareness. Most tracking apps are overly detailed and tedious to use every day. **Meat Pulse** focuses on speed and simplicity:
- Fast logging with rough portions (Small / Medium / Large).
- Basic meat categorization (Red, White, None).
- Direct conversion into estimated grams and CO2 emissions.
- Past entry edition to fix omissions or mistakes.
- Meal-time reminders so you never forget to log.

---

## 🛠️ Tech Stack

- **Platform:** Android (Min SDK 29, Target SDK 37)
- **Language:** Kotlin 2.2
- **UI:** Jetpack Compose & Material 3
- **Local Storage:** Room Database (SQLite) + Flow / Coroutines
- **Architecture:** MVVM (Model-View-ViewModel)

---

## 🗺️ Roadmap & Progress

| Step | Description | Status |
| :--- | :--- | :---: |
| **Step 1: Setup & Data Layer** | Project setup, Room DB entity (`MealEntry`), DAO, and Enums (`MeatType`, `Portion`) with gram/CO2e values. | ✅ Done |
| **Step 2: Quick Entry Screen** | Compose screen with chips to select meat type and portion, real-time gram/CO2e preview, and quick saving. | ✅ Done |
| **Step 3: History & Edition** | Feed/list of past logged meals with the ability to edit or delete any entry. | ⏳ Next |
| **Step 4: Meal Reminders** | Configurable local notifications at regular meal times (e.g., lunch and dinner). | 📅 Planned |
| **Step 5: Trends & Analytics** | Visual charts and statistics (daily/weekly/monthly aggregated intake in grams vs kg CO2e). | 📅 Planned |

---

## 🚀 Getting Started

1. Clone or open the repository in **Android Studio**.
2. Sync the project with Gradle files.
3. Run on a connected Android device or emulator.
