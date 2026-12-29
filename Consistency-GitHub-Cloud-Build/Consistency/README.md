# Consistency — Android starter project

A native Android application scaffold for the Consistency personal-discipline product.

## Included in this first build

- Kotlin + Jetpack Compose UI
- Five-tab navigation: Home, Habits, Planner, Goals, Growth
- Room local database
- Create, complete, and delete habits
- Dashboard completion percentage
- No login or account required
- Placeholder screens for modules scheduled for later iterations

## Requirements

- Android Studio (a recent stable release)
- JDK 17
- Android SDK Platform 35
- Internet connection for the first Gradle dependency sync

## Open the project

1. Extract `Consistency-Android-Studio.zip`.
2. Open Android Studio.
3. Choose **Open** and select the extracted `Consistency` folder.
4. Allow Gradle sync to complete.
5. Create an Android emulator or connect an Android phone with USB debugging enabled.
6. Press **Run**.

## Architecture

- `data/`: Room entities, DAO, database, repository
- `ui/`: ViewModel and Compose screens
- `ui/theme/`: Material 3 colour theme

## Current limitations

This is the initial development scaffold, not a Play Store release. Planner, Goals, Growth analytics, reminders, digital wellbeing, cloud sync, and automated tests are not implemented yet. Habit completion currently represents the current local toggle state; date-based history and scheduled daily resets are planned for the next iteration.

Cloud sync is intentionally not configured in this build. The app works locally without an account, and the data layer is separated to make a future opt-in backup/sync layer possible.
