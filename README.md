<!-- GLOW-LABS-README-HERO:START -->
<p align="center">
  <img width="100%" src="https://capsule-render.vercel.app/api?type=waving&height=220&section=header&color=0%3A064E3B%2C100%3A0F766E&text=Financer%20Pro&fontSize=54&fontColor=FFFFFF&fontAlignY=36&desc=Personal%20finance%2C%20made%20clearer&descAlignY=60&animation=fadeIn" alt="Financer Pro banner" />
</p>
<p align="center">
  <a href="https://github.com/Vvixek-Personal/Financer-Pro"><img src="https://img.shields.io/github/stars/Vvixek-Personal/Financer-Pro?style=for-the-badge&logo=github&label=stars" alt="GitHub stars" /></a>
  <img src="https://img.shields.io/github/commit-activity/t/Vvixek-Personal/Financer-Pro?style=for-the-badge&logo=git&label=commit%20activity" alt="Commit activity" />
  <img src="https://img.shields.io/github/forks/Vvixek-Personal/Financer-Pro?style=for-the-badge&logo=github&label=forks" alt="Forks" />
  <img src="https://img.shields.io/github/issues/Vvixek-Personal/Financer-Pro?style=for-the-badge&logo=github&label=issues" alt="Open issues" />
  <img src="https://img.shields.io/github/last-commit/Vvixek-Personal/Financer-Pro/main?style=for-the-badge&logo=github&label=last%20commit" alt="Last commit" />
  <img src="https://img.shields.io/github/contributors/Vvixek-Personal/Financer-Pro?style=for-the-badge&logo=github&label=contributors" alt="Contributors" />
  <img src="https://img.shields.io/github/repo-size/Vvixek-Personal/Financer-Pro?style=for-the-badge&label=repository%20size" alt="Repository size" />
  <img src="https://img.shields.io/github/languages/top/Vvixek-Personal/Financer-Pro?style=for-the-badge&label=primary%20language" alt="Primary language" />
</p>
<p align="center">
  <a href="https://github.com/Vvixek-Personal/Financer-Pro"><img src="https://img.shields.io/badge/EXPLORE-REPOSITORY-161B22?style=for-the-badge&logo=github&logoColor=white" alt="Explore repository" /></a>
  <a href="https://github.com/Vvixek-Personal/Financer-Pro/issues"><img src="https://img.shields.io/badge/REPORT-AN_ISSUE-E5322D?style=for-the-badge" alt="Report an issue" /></a>
  <a href="https://github.com/Vvixek-Personal/Financer-Pro/releases"><img src="https://img.shields.io/badge/VIEW-RELEASES-238636?style=for-the-badge&logo=github&logoColor=white" alt="View releases" /></a>
</p>
<p align="center"><strong>Vivek Singh · Glow Labs</strong> &nbsp; <img src="https://img.shields.io/badge/DOCS-26%20DEC%202026-64748B?style=flat-square" alt="Documentation refreshed 26 December 2026" /></p>
<!-- GLOW-LABS-README-HERO:END -->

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

## Latest published Android build

The latest published GitHub release is **v1.31.1**. Download the APK directly: [Financer-Pro-v1.31.1.apk](https://github.com/Vvixek-Personal/Financer-Pro/releases/download/v1.31.1/Financer-Pro-v1.31.1.apk) · [View release notes and history](https://github.com/Vvixek-Personal/Financer-Pro/releases).

This is a CI-generated **debug APK for testing**, not a production-signed Play Store build. For an Android update, verify the package ID, version code and signing certificate before installing it over an existing app.



## Builds and releases

The scheduled Android APK publishing workflow has been removed. Normal pushes, pull requests and README changes do not automatically build or publish a new release. Any previously published releases and APK assets remain available on the [GitHub Releases page](https://github.com/Vvixek-Personal/Financer-Pro/releases).

For local testing, open the project in Android Studio, sync Gradle and build the app's debug variant. This repository does not currently include Gradle wrapper scripts, so use Android Studio's configured Gradle installation. A debug APK is for testing and should not be presented as a production-signed update.

To distribute a new version, build a release-signed APK with the app's persistent signing key, verify the APK signature and version code, then publish it manually through GitHub Releases. Android updates must use the same signing certificate as the installed version.

## License

No LICENSE file is currently present. All rights remain with the respective copyright holder unless a license is added.

## Maintainer & project links

> **Documentation refreshed:** 26 December 2026. This README was checked against the current `main` branch; use the linked Releases page to confirm which packaged builds are published.

Maintained by **Vivek Singh** · **Glow Labs**.

- **Repository:** [Financer-Pro](https://github.com/Vvixek-Personal/Financer-Pro)
- **Issues and feedback:** [Open an issue](https://github.com/Vvixek-Personal/Financer-Pro/issues)
- **Releases:** [View all releases](https://github.com/Vvixek-Personal/Financer-Pro/releases)
- **GitHub profile:** [@Vvixek-Personal](https://github.com/Vvixek-Personal)

© 2026 Vivek Singh · Glow Labs.

## Connect with me

- **GitHub:** [@Vvixek-Personal](https://github.com/Vvixek-Personal)
- **Studio:** Glow Labs

---

## Additional project notes


## Engineering and maintenance notes

### Data integrity

Financial applications need consistent treatment of amounts, currencies, dates and account balances. Prefer precise numeric representations over floating-point arithmetic for money, and keep calculations in a well-defined domain/data layer. When changing persisted models, provide a migration and retain compatibility with existing user data.

### Practical verification

Before merging a change, check the affected screen, empty and populated states, data persistence after process restart, and any related export or restore flow. Test recurring items and date-based summaries across month and year boundaries where applicable.

### Release discipline

Use a monotonically increasing version code for Android updates and preserve the same signing identity across releases. Review the generated APK and release notes before publishing. Repository documentation changes alone should not trigger an application release.
