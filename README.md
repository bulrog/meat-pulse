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

### Phase 1: MVP Initial (Terminé)

| Step | Description | Status |
| :--- | :--- | :---: |
| **Step 1: Setup & Data Layer** | Project setup, Room DB entity (`MealEntry`), DAO, and Enums (`MeatType`, `Portion`, `MealPeriod`) with gram/CO2e values. | ✅ Done |
| **Step 2: Quick Entry Screen** | Compose screen with date/period picker (Today, Yesterday, DatePicker + Lunch/Dinner), meat chips, real-time CO2e preview, and saving. | ✅ Done |
| **Step 3: History & Edition** | Feed of past logged meals with full edition (change date, lunch/dinner period, portion, meat type) and deletion. | ✅ Done |
| **Step 4: Meal Reminders** | Configurable local notifications at regular meal times (12:00 lunch and 20:00 dinner) via WorkManager and permission handling. | ✅ Done |
| **Step 5: Trends & Analytics** | Visual charts and statistics (7-day, 30-day, and full-year overview with monthly averages and clickable month drill-down into daily view in grams vs kg CO2e). | ✅ Done |

---

### Phase 2: Améliorations UX & Personnalisation (Terminé)

| Étape | Titre | Description détaillée | Statut |
| :--- | :--- | :--- | :---: |
| **Étape 2.1** | **Correction de l'ordre antichronologique** | Inverser l'ordre des repas pour une même journée dans l'historique : afficher le repas du soir au-dessus du repas du midi (ordre strictement antichronologique). | ✅ Done |
| **Étape 2.2** | **Détection des repas manquants (Cartes rouges)** | Dans l'historique, identifier les repas non renseignés (midi ou soir) pour chaque jour passé et afficher une carte d'alerte rouge avec action rapide pour saisir le repas manquant. | ✅ Done |
| **Étape 2.3** | **Menu Réglages complet (Icône engrenage)** | Remplacer l'icône et l'intitulé "Rappels" (⏰) de la barre inférieure par un menu "Réglages" (⚙️). Y intégrer la gestion des alarmes existante et préparer les sections de configuration. | ✅ Done |
| **Étape 2.4** | **Personnalisation des portions & facteurs CO2e** | Permettre à l'utilisateur de configurer les poids (g) pour petite/moyenne/grande portion et les ratios d'émissions (kg CO2e/kg) pour viande blanche et rouge, avec persistance dans les préférences. | ✅ Done |
| **Étape 2.5** | **Infobulles explicatives & liens sources** | Ajouter une icône d'aide (?) à côté de chaque réglage ouvrant une boîte de dialogue explicative détaillant l'origine du calcul avec un lien cliquable vers la source web officielle. | ✅ Done |
| **Étape 2.6** | **Option d'imputation par la moyenne mensuelle** | Ajouter une option dans les réglages permettant, pour les repas oubliés/non saisis, d'appliquer automatiquement la moyenne observée sur les 30 derniers jours pour les calculs de tendances, modifiable ultérieurement. | ✅ Done |
| **Étape 2.7** | **Son de notification personnalisé ("Yum Yum")** | Ajout du son de notification personnalisé `yumyum.mp3`, option d'activation/désactivation dans les réglages, bouton test immédiat et attribution à l'auteur (Larakaa sur Freesound). | ✅ Done |

---

### Phase 3: Nouvelles fonctionnalités & Internationalisation (Planifié)

| Étape | Titre | Description détaillée | Statut |
| :--- | :--- | :--- | :---: |
| **Étape 3.1** | **Volume des notifications réglable** | Ajouter un curseur de volume dans les réglages pour ajuster le volume du son de notification (ou utiliser le flux alarme/média/amplification logicielle si le canal système est trop bas). | ⏳ À faire |
| **Étape 3.2** | **Axes et unités sur les graphiques** | Afficher clairement les axes et unités sur les graphiques de tendance : valeurs en Y (`g` ou `kg CO2e` avec repères min/max/intermédiaires) et dates/jours en X. | ⏳ À faire |
| **Étape 3.3** | **Détail du jour au clic sur une barre** | Sur le graphique journalier, permettre de toucher une barre pour sélectionner ce jour précis et afficher en dessous la liste des repas saisis pour cette journée. | ⏳ À faire |
| **Étape 3.4** | **Export & Import du journal (JSON/CSV)** | Ajouter dans les réglages la possibilité d'exporter tout l'historique vers un fichier (partageable vers PC/autre téléphone) et de réimporter un fichier existant. | ⏳ À faire |
| **Étape 3.5** | **Streaks (séries sans viande)** | Afficher les séries de jours consécutifs sans viande rouge et sans viande blanche : nombre de jours actuels depuis la dernière consommation et record maximum atteint. | ⏳ À faire |
| **Étape 3.6** | **Catégorie Poisson (`FISH`)** | Ajouter le poisson comme catégorie dédiée (portions personnalisables, facteur CO2e ~5 kg/kg, couleurs/icônes, prise en compte dans les graphiques et streaks). | ⏳ À faire |
| **Étape 3.7** | **Externalisation des textes & Anglais (i18n)** | Extraire tous les textes de l'application dans `res/values/strings.xml` (FR) et `res/values-en/strings.xml` (EN), avec un sélecteur de langue dans les réglages. | ⏳ À faire |

---

## 🎵 Credits & Attributions

- Notification Sound: *"503492__larakaa__yumyum"* by [Larakaa on Freesound](https://freesound.org/people/Larakaa/sounds/503492/) (Creative Commons License).

---

## 🚀 Getting Started

1. Clone or open the repository in **Android Studio**.
2. Sync the project with Gradle files.
3. Run on a connected Android device or emulator.
