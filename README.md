<p align="center">
  <img src="docs/assets/banner.png" alt="CalcHub — 42 Offline Financial Calculators" width="100%" />
</p>

<div align="center">

# CalcHub

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Platform](https://img.shields.io/badge/Platform-Android-brightgreen.svg)](https://www.android.com)
[![Unit Tests](https://github.com/hbhadauria/CalcHub/actions/workflows/unit-test.yml/badge.svg)](https://github.com/hbhadauria/CalcHub/actions/workflows/unit-test.yml)
[![Build Bundle](https://github.com/hbhadauria/CalcHub/actions/workflows/build-bundle.yml/badge.svg)](https://github.com/hbhadauria/CalcHub/actions/workflows/build-bundle.yml)
[![CodeQL](https://github.com/hbhadauria/CalcHub/actions/workflows/codeql.yml/badge.svg)](https://github.com/hbhadauria/CalcHub/actions/workflows/codeql.yml)
[![codecov](https://codecov.io/gh/hbhadauria/CalcHub/branch/main/graph/badge.svg)](https://codecov.io/gh/hbhadauria/CalcHub)
[![Release](https://img.shields.io/github/v/release/hbhadauria/CalcHub)](https://github.com/hbhadauria/CalcHub/releases/latest)

**100% offline-first Indian personal finance toolkit for Android — 42 calculators, Interactive Learn Lab, and Tools Lab.**

[**Live Web PWA**](https://hbhadauria.github.io/calchub-web/) · [**Web Repo**](https://github.com/hbhadauria/calchub-web) · [**Google Play**](https://play.google.com/store/apps/details?id=com.hsb.calchub)

</div>

---

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/assets/01_home.png" alt="Home Discovery Hub" width="240" /><br /><sub><b>Home Hub &amp; Search</b></sub></td>
    <td align="center"><img src="docs/assets/02_sip.png" alt="SIP Wealth Builder" width="240" /><br /><sub><b>SIP Wealth Builder</b></sub></td>
    <td align="center"><img src="docs/assets/03_home_loan.png" alt="Home Loan Prepayment" width="240" /><br /><sub><b>Home Loan Prepayment</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/assets/04_tools_vault.png" alt="Tools Lab and Scenario Vault" width="240" /><br /><sub><b>Tools Lab &amp; Vault</b></sub></td>
    <td align="center"><img src="docs/assets/05_learn_lab.png" alt="Interactive Learn Lab" width="240" /><br /><sub><b>Interactive Learn Lab</b></sub></td>
    <td align="center"><img src="docs/assets/06_themes.png" alt="4 Adaptive Visual Themes" width="240" /><br /><sub><b>4 Adaptive Themes</b></sub></td>
  </tr>
</table>

---

## Build & Run

### Prerequisites
- JDK 25
- Recent Android Studio with SDK 37 support (`minSdk 26`, `compileSdk 37`)

### Steps
1. Clone the repository:
   ```bash
   git clone https://github.com/hbhadauria/CalcHub.git
   ```
2. Open in **Android Studio**.
3. Sync the Gradle project.
4. Run on an emulator or physical device.

## Tech Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose, Material 3, adaptive single/two-pane layouts
- **Local Storage**: Jetpack DataStore (Preferences)
- **Architecture**: MVVM
- **Build**: Gradle KTS, Version Catalogs

## Features
CalcHub includes 42 offline financial calculators across 6 categories:
- **Investment (13)**: SIP, Step-up SIP, Lumpsum, FD, PPF, RD, SSY, EPF, NSC, SWP, MF Returns, Goal SIP, Spend vs. Invest.
- **Loan (7)**: EMI, Home Loan, Car Loan, Flat vs Reducing, Loan Prepayment, Credit Card EMI, Buy vs. Rent.
- **Tax (6)**: Income Tax, GST, HRA, TDS, Capital Gains, Freelance Tax.
- **Retirement (5)**: NPS, Retirement, Gratuity, APY, FIRE / Coast-FIRE.
- **Trading (5)**: Brokerage, Stock Average, CAGR, XIRR, Margin.
- **Other (6)**: Simple Interest, Compound Interest, Salary, Inflation, Post Office MIS, SCSS.
- **Interactive Learn Lab**: Life-stage playbooks, zero-typing guess challenges, myth vs. math cards, live sandbox missions, mastery rings, and offline progress tracking.
- **Tools Lab & Local Scenario Vault**: Monthly surplus comparison (SIP vs. loan prepayment), INR unit/word conversions, Rule of 72/114/144, formula directory, and saved scenarios with exact input restoration.
- **Summaries, Next Steps & Themes**: Plain-language outcome summaries, connected next-step links, offline PNG verdict share cards, and 4 adaptive skins (Aurora, Ledger Paper, Dot Matrix, Minimal Black) across Light, Dark, and System modes.

## Privacy Policy
CalcHub is strictly **offline-first** with zero network permissions:
- **No Data Collection**: No financial inputs, usage history, or telemetry ever leave your device.
- **Local Storage**: Favorites, theme choices, saved scenarios, and Learn Lab progress are persisted privately on your phone using Jetpack DataStore.
- **No Ads or Analytics**: The app contains zero advertising or analytics SDKs.
- **Educational Estimates Only**: Independent educational calculator — not affiliated with or endorsed by any government agency. Verify important tax, loan, and investment rules independently.

> [!WARNING]
> **Security Note**: When submitting Issues or Pull Requests, please ensure you do not include any API keys, passwords, or personal financial data.
