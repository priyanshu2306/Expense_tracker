<div align="center">
  <h1>💰 Expense Tracker</h1>
  <p>A 100% offline personal finance companion to track expenses, manage wallets, plan budgets, and analyze spending.</p>
</div>

---

## 📱 About The App

Expense Tracker is a modern, privacy-first Android app built with Kotlin and Jetpack Compose. All financial data stays locally on your device — no accounts, no cloud sync, and no internet permission required.

Whether you're logging daily expenses, transferring money between wallets, setting monthly category budgets, or reviewing 6-month spending trends, everything stays organized and fast.

## ✨ Key Features

- **📊 Dashboard & Analytics**: Track total balance, income, and expenses for the current month or all time, explore interactive category donut charts, and compare 6-month income vs. expense trends in the **Analytics** tab.
- **💼 Nested Accounts & Wallets**: Organize wallets under account groups (e.g., *Personal* → Bank/Cash, *Business* → Card/Cash) with opening balances and optional balance reconciliation. Inside a wallet, Expense/Income entries stay scoped to that account group so you don't accidentally log into the wrong account.
- **🔁 Wallet-to-Wallet Transfers**: Transfer funds across any wallet and account group without inflating your income or expense totals. Multi-group wallets are labeled with their parent group (e.g., `Cash (Personal)`).
- **🧾 Activity Feed & Filters**: Search and filter across all transactions by date range (including custom ranges), type (Expense, Income, Transfer), wallet, or category — plus **Undo** on delete.
- **🎯 Monthly Budgets**: Set an overall monthly budget and per-category spending limits with progress tracking and remaining days in the month.
- **⏱️ Recurring Transactions**: Schedule repeating bills, subscriptions, or salary with automatic posting via WorkManager or launch reminders.
- **🏷️ Custom & Built-in Categories**: Manage expense, income, or dual-type categories with custom icons and colors.
- **🎨 Themes & True-Black AMOLED**: Choose from **System**, **Light**, **Dark**, and **AMOLED** modes. Tap the top-right icon on Home to quickly cycle **Light → Dark → AMOLED** (`System` stays in Settings).
- **💾 Backup & Restore (JSON + CSV)**: Export and restore full JSON backups or export CSV spreadsheets using Android's native file picker, with built-in **Share** and `Downloads/ExpenseTracker/` fallbacks.
- **🔐 Biometric / Device PIN Lock**: Optional app lock using Android BiometricPrompt / device credentials.
- **💱 Multi-Currency Support**: Formats INR (with Indian digit grouping), USD, EUR, GBP, JPY, AUD, and CAD.
- **🔒 100% Offline & Local Storage**: Powered by Room SQLite with explicit schema migrations (`v4 → v5`) and no destructive fallbacks.

## 🚀 How to Install

You can install Expense Tracker directly on your Android device without building from source:

1. Go to the [**Latest Release**](https://github.com/priyanshu2306/Expense_tracker/releases/latest) page.
2. Under **Assets**, download **`expense-tracker-v2.0.apk`**.
3. Open the downloaded `.apk` file on your Android device.
4. If prompted, allow your browser or file manager to **"Install unknown apps"** in Android Settings.
5. Follow the on-screen instructions to install and start tracking!

### Upgrading from `v1.0`
Install `v2.0` directly over `v1.0` — your existing wallets and transactions are preserved and migrated automatically. *(Note: only if your Android device shows a signature conflict, back up your data, uninstall the older version first, and then install `v2.0`.)*

## 📸 Screenshots

<p align="center">
<img width="180" alt="Screenshot_20261226-001449" src="https://github.com/user-attachments/assets/89ab99fd-369e-4499-bc55-21ea971ac393" />
<img width="180"  alt="Screenshot_20261226-001452" src="https://github.com/user-attachments/assets/53c3cbfa-fc52-4553-a6a4-e4ee2858bbe6" />
<img width="180"  alt="Screenshot_20261226-001504" src="https://github.com/user-attachments/assets/68dacfe7-ed03-4484-9629-819e8ebae1b5" />
<img width="180"  alt="Screenshot_20261226-001509" src="https://github.com/user-attachments/assets/b91669e8-6245-48b7-8042-912a6833cb9a" />
<img width="180"alt="Screenshot_20261226-002322" src="https://github.com/user-attachments/assets/41fda622-d773-4ec5-bd6c-96be0baa8713" />


</p>

---

## 🛠️ Technical Details (For Developers)

- **Language & UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Architecture:** Modular MVVM (`data/local`, `data/repository`, `data/preferences`, `data/backup`, `data/worker`, `ui/screens`, `ui/components`, `ui/viewmodel`)
- **Persistence:** Room 2.7.1 (`exportSchema = true`, explicit migrations `MIGRATION_3_4` and `MIGRATION_4_5`), Preferences DataStore
- **Background & Security:** WorkManager, AndroidX BiometricPrompt, `FileProvider` + Storage Access Framework
- **SDK Targets:** `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`
- **Tests & CI:** JVM unit tests (`FinanceUtilsTest`, Robolectric `DatabaseAndMigrationTest`), Android Lint, and GitHub Actions workflow (`.github/workflows/android-build.yml`)

### Local Build & Verification
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
```

## 📜 License
Distributed under the MIT License.
