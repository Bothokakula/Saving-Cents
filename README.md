# 💰 Saving Cents

[![Android CI](https://github.com/Bothokakula/Saving-Cents/actions/workflows/android.yml/badge.svg)](https://github.com/Bothokakula/Saving-Cents/actions/workflows/android.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-API_24%2B-3DDC84?logo=android&logoColor=white)
![Supabase](https://img.shields.io/badge/Supabase-3ECF8E?logo=supabase&logoColor=white)

An offline-first Android budgeting app. Users log expenses against their own categories, attach receipt photos, set a monthly minimum and maximum spending goal, and see their spending per category on a chart, with a gauge showing whether they're on target.

Built as a team project for **PROG7313 (Open Source Coding)** at The IIE's Varsity College.

## 👥 Team

Built by team **ByteBuilders**: Uthandile Nkosi, Botho Kakula and Pearl Mashaba.

## ✨ Features

- **Accounts:** register and log in, with salted SHA-256 password hashing and an enforced password policy
- **Categories:** create custom categories with colours, in a live-updating list (Room + Kotlin Flow)
- **Expenses:** record the date, start and end times, amount, description and category, plus an optional receipt photo from the camera or gallery
- **Monthly goals:** set a minimum and maximum spending band
- **Reports:** a per-category spending chart (MPAndroidChart) and a goal-status gauge
- **Offline-first sync:** everything is saved locally in Room first, then mirrored to Supabase (PostgreSQL) when online

---

## Status
All data is persisted to a local **Room (SQLite)** database and additionally
mirrored to an **online Supabase (PostgreSQL)** database. The app is
offline-first: it works with no connection, and best-effort syncs each write to
Supabase when configured.

---

## Quick start

### Demo login

A demo account is seeded automatically the first time the app launches:

| Field | Value |
| ----- | ----- |
| Username / e-mail | `demo` |
| Password | `demo` |

You can also tap **Sign up** on the login screen to create a fresh account. Registration enforces the password rules from the design mockups: **at least 8 characters, including 1 uppercase letter, 1 lowercase letter, 1 number, and 1 symbol.**

### Run from Android Studio

1. Clone the repo and open the project folder in Android Studio (a recent version that supports AGP 9.x).
2. Wait for Gradle sync to finish — first sync downloads Room 2.8.4, KSP, Coil, etc.
3. **Tools → Device Manager** → start (or create) an emulator running **API 26+**.
4. Pick the `app` run configuration and press **Run ▶**.

### Run from the command line

```bash
./gradlew assembleDebug              # build the APK
./gradlew installDebug               # install onto a connected device/emulator
```

The signed debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

---

## Tech stack

| Concern | Choice |
| ------- | ------ |
| Language | Kotlin 2.0.21 |
| Build | Android Gradle Plugin 9.1.x (Kotlin built-in), Gradle 9.x |
| Min SDK | 24 (Android 7.0) – with `core-library-desugaring` for `java.time` |
| Target SDK | 36 |
| UI | XML layouts + Activities + ViewBinding + Material Components |
| Persistence (local) | Room 2.8.4 (KSP) |
| Persistence (online) | Supabase / PostgreSQL via its PostgREST API (OkHttp) |
| Charts | MPAndroidChart 3.1.0 (JitPack) |
| Async | Kotlin Coroutines + `lifecycleScope` |
| Image loading | Coil |
| Photo capture | Activity Result APIs (`TakePicture`, `PickVisualMedia`) + `FileProvider` |

---

## Project structure

```text
app/src/main/java/com/example/android/
├── SavingCentsApp.kt          # Application — exposes the Room DB and runs the seeder
├── data/
│   ├── AppDatabase.kt         # @Database, singleton, migration policy
│   ├── Seeder.kt              # First-launch demo user + default categories
│   ├── dao/
│   │   ├── UserDao.kt         # findByEmail, findByUsername, insert
│   │   ├── CategoryDao.kt     # observeForUser (Flow), insert, count
│   │   ├── ExpenseDao.kt      # insert + spendByCategory / totalSpent aggregates
│   │   └── GoalDao.kt         # upsert + observe the user's min/max band
│   ├── entity/
│   │   ├── User.kt            # username, email, firstName, lastName, hashed password
│   │   ├── Category.kt        # name + colorHex, FK -> users
│   │   ├── Expense.kt         # date/start/end/amount/desc/photoUri, FK -> users + categories
│   │   └── BudgetGoal.kt      # monthly minCents/maxCents band, FK -> users
│   └── remote/
│       └── SupabaseSync.kt    # Best-effort PostgREST upserts to the online DB
├── ui/
│   ├── login/LoginActivity.kt
│   ├── register/RegisterActivity.kt
│   ├── main/MainActivity.kt
│   ├── categories/{CategoriesActivity,CategoryAdapter}.kt
│   ├── expense/AddExpenseActivity.kt
│   ├── goals/SetGoalsActivity.kt           # set monthly min/max goals
│   └── reports/{ReportsActivity,GoalProgressView}.kt  # graph + goal-status gauge
└── util/
    ├── Session.kt             # In-memory holder of the signed-in user
    ├── PasswordHasher.kt      # SHA-256 + per-user salt
    ├── PhotoHelper.kt         # FileProvider plumbing for camera & gallery photos
    ├── Money.kt               # cents <-> Rand formatting helpers
    └── Validators.kt          # Email + password-policy rules
```

### Navigation flow

```text
Login ─┬─► Main ─┬─► Categories  (list + add)
       │        ├─► Add expense (date/time, category, photo, save)
       │        ├─► Reports & insights (per-category graph + goal-status gauge)
       │        └─► Monthly goals (set min/max spend band)
       └─► Register ─► Main
```

---

## Online database (Supabase)

 We use **Supabase** (hosted PostgreSQL) instead of Firebase.

**Cost:** the Supabase **Free tier** (500 MB database, 5 GB egress) is more than
enough for this app — there is no cost to run it.

### One-time setup

1. Create a free project at <https://supabase.com>.
2. In the dashboard go to **SQL Editor → New query**, paste the contents of
   [`supabase/schema.sql`](supabase/schema.sql), and **Run** it. This creates the
   `categories`, `expenses`, and `budget_goals` tables with permissive
   prototype RLS policies.
3. Go to **Project Settings → API** and copy the **Project URL** and the
   **anon public** key.
4. Paste them into your **user-level** Gradle properties file, **not** the one in this repo, so the
   keys never get committed: `~/.gradle/gradle.properties` on macOS/Linux, or
   `C:\Users\<you>\.gradle\gradle.properties` on Windows.

   ```properties
   SUPABASE_URL=https://YOUR-PROJECT.supabase.co
   SUPABASE_ANON_KEY=eyJhbGci...your-anon-key...
   ```

5. Rebuild. From now on every category, expense, and goal you save is mirrored
   to Supabase. Open the **Table Editor** in the Supabase dashboard during the
   demo to show the rows arriving online.

> The anon key is the *public* client key and is designed to ship in the APK, *provided* Row Level
> Security policies restrict what it can do. The included `schema.sql` uses permissive prototype
> policies, so tighten them (per-user `auth.uid()` checks) before any real-world use. Leaving the two values blank simply runs the
> app fully offline (Room only), so it always builds and runs.

### How sync works

Room remains the local source of truth (offline-first). On each save the app
fires a best-effort `upsert` to Supabase's auto-generated REST API
([`SupabaseSync`](app/src/main/java/com/example/android/data/remote/SupabaseSync.kt))
on a background thread. Network/credential failures are logged and ignored so
the local experience never breaks.

---

## Architecture notes

- **Single source of truth** — every screen reads from the Room database via DAOs. The categories list streams updates with `Flow`, so adding a new category instantly refreshes the list.
- **Photos** are copied into the app's private `filesDir/photos/` directory when picked from the gallery, so the URI stays valid across process death (gallery URIs are otherwise transient). Camera captures write directly into the same folder via a `FileProvider` declared in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml).
- **Time storage** — to keep Room simple we avoid type converters. Dates are stored as `epochDay` (Long), times as minute-of-day (Int 0..1439), and amounts as cents (Long).
- **Passwords** are hashed with SHA-256 and a 16-byte per-user salt before being stored. The salt is generated with `SecureRandom`. This is appropriate for a coursework prototype; a production app should use a purpose-built KDF such as Argon2 or PBKDF2.
- **Schema migrations** — the prototype uses `fallbackToDestructiveMigration(dropAllTables = true)` so the local DB is recreated whenever the schema changes. Existing test data is wiped on schema bumps. Production releases should switch to hand-written `Migration` objects.

### Logging

All activities log their key state transitions via `android.util.Log` so you can follow what's happening in **Logcat**:

| Tag | Where | Sample messages |
| --- | ----- | --------------- |
| `LoginActivity` | [`LoginActivity.kt`](app/src/main/java/com/example/android/ui/login/LoginActivity.kt) | "Login succeeded for demo", "Login failed for demo" |
| `RegisterActivity` | [`RegisterActivity.kt`](app/src/main/java/com/example/android/ui/register/RegisterActivity.kt) | "Registered new user id=2 email=…", "Email already registered: …" |
| `AddExpenseActivity` | [`AddExpenseActivity.kt`](app/src/main/java/com/example/android/ui/expense/AddExpenseActivity.kt) | "Saved expense id=… desc=…", "Camera capture cancelled" |

Filter by package name `com.example.android` in Logcat to see them all at once.

---

## Database inspection

To peek at the live database while the app runs:

1. **View → Tool Windows → App Inspection** in Android Studio.
2. Pick the running `com.example.android` process.
3. Select the **Database Inspector** tab and open `saving_cents.db`.

Tables: `users`, `categories`, `expenses`.

---

## 🔭 What I'd improve next

- Replace SHA-256 password hashing with PBKDF2 or Argon2, and move authentication to Supabase Auth
- Tighten the Supabase Row Level Security policies so each user can only access their own rows
- Rename the `com.example.android` package to a proper app ID
- Add hand-written Room migrations instead of destructive migration
- Add more unit tests (DAOs with an in-memory Room database) and UI tests

