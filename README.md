# FieldLog

FieldLog is an offline-first Android app built for the ID8NXT **"Works without signal"** take-home. Field agents visit shops throughout the day, log each visit even when there is no internet connection, see today's visits, and trust that nothing is lost when connectivity drops.

## Two screens

1. **Today's visits**
   - Displays today's local date, total visits logged today, and total pending visits across all dates.
   - Lists today's visits newest first using local midnight boundaries (DST-safe).
   - Each card shows shop name, color-coded outcome pill, optional note, visit time, and an accessible **Pending sync** or **Synced** badge (icon + color + text).
   - Shows a pinned top bar with a live cloud sync status pill (`Synced`, `Syncing…`, `Pending · N`, or `Failed · N`) and a **Retry sync** icon button whenever visits are pending.
   - Includes a persistent **Simulate sync failure** toggle (clearly labeled as a local fake service demo) and a friendly empty state with a pinned **Log visit** button.

2. **Log visit**
   - **Shop name** (required, inline validation).
   - **Outcome** dropdown (`Successful`, `Follow-up required`, `Unsuccessful`).
   - **Note** (optional multiline text field).
   - Guards against duplicate submissions from repeated taps.
   - Saves to Room **before** scheduling any sync and navigates back only after the local write succeeds; if saving fails, form entries are preserved and an error is shown.
   - Form draft state survives configuration changes and process death via `SavedStateHandle`.

## Architecture

Small single-module MVVM app with manual dependency injection (`AppContainer` in `FieldLogApplication.kt`) — no Hilt, Retrofit, or extra abstraction layers.

```text
app/src/main/java/com/fieldlog/app/
├── FieldLogApplication.kt   # Manual AppContainer + launch-time sync check
├── MainActivity.kt          # Hosts FieldLogApp composable (edge-to-edge)
├── data/
│   ├── VisitEntity.kt       # UUID PK, shopName, outcome, note, createdAt, syncStatus + validation
│   ├── VisitDao.kt          # Reactive Flow queries + status-only markSynced UPDATE
│   ├── FieldLogDatabase.kt  # Room database (schema exported to app/schemas/)
│   └── VisitRepository.kt   # Thin repository wrapping VisitDao
├── sync/
│   ├── SyncVisits.kt        # Pure-Kotlin sync algorithm (unit-testable on JVM)
│   ├── FakeVisitSyncService.kt # Local stub + SharedPreferences-backed failure toggle
│   ├── VisitSyncWorker.kt   # CoroutineWorker returning Result.retry() on failures
│   └── SyncScheduler.kt     # WorkManager unique chain + live SyncUiState Flow
└── ui/
    ├── Theme.kt             # Restrained light Material 3 palette + high-contrast status colors
    ├── FieldLogViewModel.kt # StateFlow dashboard state, form state, save/retry actions
    └── FieldLogScreens.kt   # TodayScreen and LogVisitScreen
```

### Why Room + WorkManager

- **Room as the single source of truth:** Every visit is written locally with status `PENDING` and a stable client-generated UUID before any sync runs. Sync only updates `syncStatus = 'SYNCED'` on an existing row after acknowledgement — a failure never deletes or overwrites visit data. Reactive `Flow` queries automatically update the dashboard when visits are saved or synced, and local midnight queries avoid drifting across time zones or daylight-saving transitions.
- **WorkManager for durable background sync:** `VisitSyncWorker` runs with a `NetworkType.CONNECTED` constraint and capped exponential backoff (`10s` initial, capped by WorkManager at 5 hours). It survives process death and app restarts, and we check for pending visits on app launch.
  - **Save / launch scheduling (`request()`):** Uses `ExistingWorkPolicy.APPEND_OR_REPLACE` on a unique work name (`fieldlog-sync`), preventing concurrent workers while guaranteeing a visit saved during an in-flight worker's snapshot gets a follow-up pass.
  - **Manual retry (`retryNow()`):** If no worker is currently `RUNNING`, uses `ExistingWorkPolicy.REPLACE` to clear any sleeping exponential backoff delay immediately (without stacking duplicate queued jobs). If a worker *is* `RUNNING`, it uses `APPEND_OR_REPLACE` so an in-flight upload is not interrupted.
  - **Live status feedback:** `SyncScheduler.observeSyncState()` maps WorkManager's `WorkInfo` Flow directly into `IDLE`, `WAITING`, `RUNNING`, or `RETRYING` so the banner honestly reflects what WorkManager is doing with zero extra libraries or database columns.

## Prerequisites

- **JDK 17** (tested with `jbr-17.0.14`)
- **Android SDK** with Platform 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)
- An Android device or emulator (API 26+) to install/run the app

## Build, run, and test

### Windows (PowerShell)

Set `JAVA_HOME` to a JDK 17 installation if it is not already your default:

```powershell
$env:JAVA_HOME = "C:\Users\<you>\.jdks\jbr-17.0.14"
```

Run unit tests, build the debug APK, and run Android Lint in one command:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
```

Install and launch on a connected device/emulator:

```powershell
.\gradlew.bat installDebug
adb shell am start -n com.fieldlog.app/.MainActivity
```

Run Room instrumented tests (requires a running device/emulator):

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

*(If your offline environment lacks the UTP Gradle plugin, you can build and run the test APK directly via `adb`:)*

```powershell
.\gradlew.bat assembleDebugAndroidTest
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb install -r app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb shell am instrument -w com.fieldlog.app.test/androidx.test.runner.AndroidJUnitRunner
```

### macOS / Linux

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
./gradlew installDebug
./gradlew connectedDebugAndroidTest
```

## How to reproduce the offline, failure, and retry demo

1. **Offline save + restart survival**
   - Turn on Airplane Mode (or disable Wi-Fi and mobile data).
   - Tap **Log visit**, enter a shop name, pick an outcome, add a note, and tap **Save visit**.
   - Confirm the visit appears immediately as **Pending sync** and the top bar shows the amber cloud-off **Pending · 1** pill with the retry sync icon button.
   - Force-stop or swipe away the app and reopen it; confirm the visit is still there.
2. **Automatic sync on reconnect**
   - Restore connectivity. WorkManager automatically runs `VisitSyncWorker`, and the badge updates to **Synced** (green cloud-check pill in the top bar).
3. **Deterministic failure and recovery**
   - Turn on **Simulate sync failure** (persisted in `SharedPreferences` across restarts).
   - Log a new visit while connected. The fake sync service throws `IOException("Simulated service failure")`; the visit remains **Pending sync**, and the top bar shows the red cloud-off **Failed · 1** pill with the retry sync icon button.
   - Turn **Simulate sync failure** off (or tap the retry sync icon button in the top bar after turning it off). `retryNow()` replaces the sleeping backoff job and the visit immediately updates to **Synced**.

## Verification performed

All checks below were actually executed and passed on this machine:

| Check | Result |
| --- | --- |
| JVM unit tests (`.\gradlew.bat testDebugUnitTest --offline`) | **Passed** — 10/10 (`SyncVisitsTest`: 6/6, `ValidationAndDateTest`: 4/4) |
| Debug APK & test APK builds (`assembleDebug`, `assembleDebugAndroidTest`) | **Passed** — 0 Kotlin compiler warnings |
| Android Lint (`.\gradlew.bat lintDebug --offline`) | **Passed** — 0 errors (fixed `android:windowLightNavigationBar` API 26 issue by moving it to `values-v27/styles.xml`) |
| Room instrumented tests (`RoomPersistenceTest` via `am instrument` on Android 16 `Pixel_7` emulator) | **Passed** — 2/2 in `0.141s` (close/reopen persistence, status-only update, exclusive date range & newest-first order) |
| Emulator end-to-end manual flow (`Pixel_7`, Android 16) | **Passed** — empty state, blank shop validation error, dropdown options, offline save (`Active default network: none`), `am force-stop` + cold restart persistence, automatic sync on reconnect, simulated failure banner + pending retention, and immediate recovery on toggling failure off |

*Not executed via Gradle UTP:* `connectedDebugAndroidTest` failed in `--offline` mode because `com.android.tools.utp:android-test-plugin-host-additional-test-output:31.12.1` was not cached; the exact same test APK was installed and executed directly with `adb shell am instrument`.

## Honest limitations & what I would do next

- **Fake sync service only:** `FakeVisitSyncService` simulates asynchronous upload delay and deterministic `IOException` failures locally. The app does not request `android.permission.INTERNET` and sends no data over the network.
- **No photo capture or screen recording:** Intentionally skipped to keep the submission focused on the core offline-first workflow and within the ~60-minute scope.
- **Next improvement — real authenticated backend with server-enforced idempotency:** Replace `FakeVisitSyncService` with an authenticated HTTP client (e.g., Retrofit/OkHttp with token refresh and TLS) that sends each visit's stable `id` UUID as an `Idempotency-Key` header. On the backend, enforce uniqueness on that key so retries after timeouts or interrupted responses never create duplicate visit records, and handle permanent `4xx` validation/auth errors separately from retryable `5xx`/network errors (moving them out of the retry loop for user review instead of retrying indefinitely).

## AI tool acknowledgement

Built with assistance from **Codex** (initial project scaffold, core architecture, and initial tests) and **Antigravity** (build/lint verification, WorkManager manual-retry backoff fix, live sync status banner, UI/accessibility polish, additional unit tests, emulator verification, and documentation), as permitted by the assignment brief.
