<div align="center">

# Financer Pro

### Personal money tracking with a clearer view of where it goes.

A native Android finance tracker for transactions, accounts, budgets and visual insights.

<br/>

<img src="https://img.shields.io/badge/ANDROID-NATIVE-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
<img src="https://img.shields.io/badge/KOTLIN-ANDROID-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
<img src="https://img.shields.io/badge/JETPACK-COMPOSE-4285F4?style=for-the-badge" alt="Jetpack Compose" />
<img src="https://img.shields.io/badge/ROOM-LOCAL_DATABASE-59666C?style=for-the-badge" alt="Room" />

<br/><br/>

<a href="https://github.com/Vvixek-Personal/Financer-Pro"><img src="https://img.shields.io/badge/VIEW-REPOSITORY-161B22?style=for-the-badge&logo=github&logoColor=white" alt="View repository" /></a>
<a href="https://github.com/Vvixek-Personal/Financer-Pro/issues"><img src="https://img.shields.io/badge/REPORT-AN_ISSUE-E5322D?style=for-the-badge" alt="Report an issue" /></a>

<br/><br/>

**Created by Vivek Singh · Glow Labs**

</div>

---

## Overview

Financer Pro is an Android personal-finance app built with Kotlin and Jetpack Compose. Financial records are stored in a local Room database and exposed to the interface through a repository and ViewModel architecture.

## Features in the current source

- **Transactions:** record income and expenses, choose categories, add notes and attach receipt imagery.
- **Accounts:** manage cash and bank-style accounts, balances and transaction assignments.
- **Budgets:** define category limits and review spending against those limits.
- **Savings goals:** set targets and track contributions.
- **Recurring entries:** configure repeating transactions and process upcoming occurrences.
- **Bills and reminders:** manage due items and schedule reminder notifications.
- **Analytics:** inspect category spending, time ranges, cash-flow trends and financial summaries.
- **Assets and net worth:** view account and asset information in a dedicated area.
- **Personalization:** configure currency, appearance, language, date/time and app preferences.
- **Data tools:** export and import records, and use local recovery/backup utilities.

The source also includes biometric-related security components and a screenshot-protection setting. Availability depends on Android hardware, OS support and permissions.

## Technology

| Layer | Implementation |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose and Material 3 |
| Persistence | Room / SQLite |
| State | ViewModel, Lifecycle and Kotlin Flow |
| Background work | WorkManager |
| Networking | Retrofit, OkHttp and Moshi |
| Images | Coil |
| Tests | JUnit, Robolectric, Compose UI and Android instrumentation |

## Requirements

- Android Studio with Android SDK support for API 36.
- A JDK supported by the Android Gradle Plugin used by this project.
- Android SDK Platform 36.
- Android 7.0 (API 24) or newer for installation.

The app currently declares minimum SDK 24, target SDK 36 and version 1.31.

## Open the project

~~~bash
git clone https://github.com/Vvixek-Personal/Financer-Pro.git
cd Financer-Pro
~~~

Open the project folder in Android Studio, allow Gradle sync to finish, install the required SDK components and run the app module on an emulator or device.

The repository currently does not include a Gradle wrapper script. Use Android Studio's configured Gradle installation or add a wrapper if you need reproducible command-line builds.

## Data and privacy

Expenses, accounts, budgets, savings goals, recurring rules and reminders are represented in the Room database. The database is local to the app installation. Removing app data or uninstalling the app can affect stored records, so export or back up important information before maintenance or device changes.

The manifest requests permissions for network access, camera/receipt handling, notifications and biometric authentication. Permission availability varies by Android version.

Financer Pro is a record-keeping and analysis tool, not professional financial, tax or investment advice. Verify imported and exported data before relying on it.

## Project structure

~~~text
app/src/main/java/com/example/
├── api/          # Network clients
├── data/         # Room entities, DAO, database and repository
└── ui/
    ├── charts/
    ├── components/
    ├── health/
    ├── insights/
    ├── projections/
    ├── screens/
    └── settings/
~~~

Database schema snapshots are stored under app/schemas. When changing a Room entity, update its migration and schema snapshot together.

## Automatic Android releases

Every push to `main` triggers [GitHub Actions](.github/workflows/android-release.yml). The workflow builds a versioned debug APK from that source commit, creates a GitHub Release, and attaches the APK automatically.

- **Latest build:** [Download from Releases](https://github.com/Vvixek-Personal/Financer-Pro/releases/latest)
- **All versions:** [Release history](https://github.com/Vvixek-Personal/Financer-Pro/releases)
- **Version format:** `vMAJOR.MINOR.PATCH`, starting from the app's current version (1.31) and incrementing for each workflow run.
- **Release notes:** generated from the commit subjects included in the build.

These are CI-generated debug APKs for testing and direct installation. They are not production-signed Play Store builds. The repository does not currently include the Gradle wrapper script; the CI workflow installs the compatible Gradle distribution itself.

## License

No LICENSE file is currently present. All rights remain with the respective copyright holder unless a license is added.

## Creator

**Vivek Singh** · **Glow Labs**

GitHub: [@Vvixek-Personal](https://github.com/Vvixek-Personal)

© 2026 Vivek Singh · Glow Labs.
