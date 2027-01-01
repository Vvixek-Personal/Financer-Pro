<p align="center">
  <img width="100%" src="https://capsule-render.vercel.app/api?type=waving&height=190&section=header&color=0%3A064E3B%2C100%3A0F766E&text=Financer%20Pro&fontSize=52&fontColor=FFFFFF&fontAlignY=38&desc=Personal%20finance%20tracking%20with%20a%20clearer%20view%20of%20your%20money.&descAlignY=60&animation=fadeIn" alt="Financer Pro banner">
</p>
<p align="center"><a href="https://github.com/Vvixek-Personal/Financer-Pro"><img src="https://img.shields.io/github/stars/Vvixek-Personal/Financer-Pro?style=flat-square&logo=github&label=stars" alt="GitHub stars"></a>
  <img src="https://img.shields.io/github/commit-activity/m/Vvixek-Personal/Financer-Pro?style=flat-square&logo=git&label=commit%20activity" alt="Monthly commit activity">
  <img src="https://img.shields.io/github/last-commit/Vvixek-Personal/Financer-Pro?style=flat-square&logo=github&label=last%20updated" alt="Last commit">
  <a href="https://github.com/Vvixek-Personal/Financer-Pro">Repository</a> · <a href="https://github.com/Vvixek-Personal/Financer-Pro/issues">Issues and feedback</a>
</p>

<div align="center">

# Financer Pro

### Personal finance tracking with a clearer view of your money.

**Vivek Singh · Glow Labs**

</div>

---

## Overview

Financer Pro is a native Android personal-finance application built with Kotlin and Jetpack Compose. It uses a local Room database for financial records and a repository/ViewModel architecture to connect stored data with the interface.

The app focuses on the everyday cycle of personal finance: record transactions, organise accounts, set spending limits, plan savings and review spending patterns.

## Features

- **Transactions:** record income and expenses, choose categories, add notes and attach receipt imagery.
- **Accounts:** manage cash and bank-style accounts, balances and transaction assignments.
- **Budgets:** set category limits and compare spending with those limits.
- **Savings goals:** define targets and track contributions.
- **Recurring entries:** configure repeating transactions and process upcoming occurrences.
- **Bills and reminders:** manage due items and schedule reminder notifications.
- **Analytics:** review category spending, time ranges, cash-flow trends and summaries.
- **Assets and net worth:** view account and asset information together.
- **Personalisation:** configure currency, appearance, language, date/time and app preferences.
- **Data tools:** export and import records and use local recovery utilities.

Biometric-related components and screenshot-protection settings are also present. Availability depends on Android hardware, OS support and granted permissions.

## Technology

| Layer | Implementation |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose · Material 3 |
| Persistence | Room · SQLite |
| State | ViewModel · Lifecycle · Kotlin Flow |
| Background work | WorkManager |
| Networking | Retrofit · OkHttp · Moshi |
| Images | Coil |
| Testing | JUnit · Robolectric · Compose UI · Android instrumentation |

## Build and run

### Requirements

- Android Studio with Android SDK Platform 36.
- Android 7.0 (API 24) or newer for installation.
- A JDK supported by the configured Android Gradle Plugin.

~~~bash
git clone https://github.com/Vvixek-Personal/Financer-Pro.git
cd Financer-Pro
~~~

This repository does not currently include Gradle wrapper scripts. Open the project in Android Studio, sync Gradle and build the debug variant using the configured Gradle installation.

## Data and privacy

Transactions, accounts, budgets, savings goals, recurring rules and reminders are represented in the local Room database. Removing app data or uninstalling the app can affect these records. Export or back up important information before maintenance or changing devices.

The app requests permissions for network access, camera/receipt handling, notifications and biometric authentication. Permission availability varies by Android version.

Financer Pro is a record-keeping and analysis tool, not professional financial, tax or investment advice. Verify imported and exported data before relying on it.

## Builds and releases

Previously published GitHub Releases remain available from the [release history](https://github.com/Vvixek-Personal/Financer-Pro/releases). The scheduled APK publishing workflow has been removed; ordinary pushes and README changes do not automatically publish a new release.

A debug APK is for testing, not production distribution. A distributable Android update should be built with the persistent release signing key and checked for the correct package, version and signature.

---

## Connect with me

- **Developer:** Vivek Singh
- **Studio:** Glow Labs
- **GitHub:** [@Vvixek-Personal](https://github.com/Vvixek-Personal)
- **Project:** [Financer-Pro](https://github.com/Vvixek-Personal/Financer-Pro)

_No LICENSE file is currently included in this repository._

