# Gamified Habit Tracker

An RPG-inspired personal development and habit tracking Android application built with **Kotlin**, **Jetpack Compose**, and **Room (SQLite)**.

## Download
You can download the latest installable Android APK from the [Releases](../../releases) page.

## Key Features
- **Custom Player Profile:** Editable Player Name (defaults to `Player`) and Job Title stored persistently in Room.
- **Manual Quest & Mission System:** Create custom Quests composed of individual Missions with optional deadlines, overdue detection, and custom rewards.
- **Persistent Dual Stopwatches:** Independent epoch-timestamp stopwatches for Quest elapsed time and Mission active practice time that survive app restarts and exclude paused time.
- **XP & Level Progression:** Expandable Level 1–200+ progression curve using an embedded power-law formula (`floor(1000 * (L - 1)^1.55)`).
- **Rank System:** Personal ranks tied to Player Level (`E-Rank` through `D`, `C`, `B`, `A`, `S`, `National Level`, and `Monarch`).
- **Dynamic Attributes & Status Window:** Five core stats (`STR`, `AGI`, `PER`, `VIT`, `INT`) with scaling point costs (`100 + 25 * floor(S / 5)`), plus Vitality-scaled **HP** and Intelligence-scaled **MP** bars.
- **Skill Mastery Tracking:** Independent Skill levels (1–10, *Beginner* to *Grandmaster*) driven strictly by accumulated active practice hours.
- **Data Integrity:** Atomic Room database transactions ensure XP, Stat Points, and Practice Hours are awarded exactly once per completed Mission and permanently preserved even if a completed Quest is deleted.
- **System Audio Feedback:** Low-latency `SoundPool` integration with built-in synthesized fallback chimes.

## Tech Stack
- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3 (Dark Futuristic Theme with `#A855F7` accents)
- **Persistence:** Room (SQLite) + Coroutines / Flow
- **Architecture:** Single-Activity MVVM (`Repository` + `ViewModel` + `StateFlow`)

## How to Run Locally
1. Clone the repository:
   ```bash
   git clone [https://github.com/jalalcodes/Gamified-Habit-Tracker.git](https://github.com/jalalcodes/Gamified-Habit-Tracker.git)
