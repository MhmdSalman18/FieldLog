# FieldLog

An offline-first Android app built for the ID8NXT **"Works without signal"** take-home. Field agents visit shops throughout the day, log each visit even with no internet connection, see today's visits, and trust that nothing is lost when connectivity drops.

## Screenshots

| Empty state (Synced) | Log a visit | Saved offline (Pending) | Sync failure & retry | All visits synced |
| :---: | :---: | :---: | :---: | :---: |
| ![Empty state showing Synced pill](docs/screenshots/today-empty.png) | ![Log a visit form with outcome dot](docs/screenshots/log-visit.png) | ![Offline visit pending sync](docs/screenshots/today-offline-pending.png) | ![Failed sync pill and retry button](docs/screenshots/today-failed-retry.png) | ![All three visits synced](docs/screenshots/today-synced.png) |

## Two screens

1. **Today's visits**
   - Pinned top bar with live cloud sync status pill (`Synced`, `Syncing…`, `Pending · N`, or `Failed · N`) and a tonal **Retry sync** icon button whenever visits are pending.
   - Today's local date, deep-teal **Visits today** summary card, and semantic **Pending · all dates** card (neutral when `0`, amber when pending, rose after a failed attempt).
   - Lists today's visits newest first using local midnight boundaries (DST-safe).
   - Each card shows a shop monogram avatar, shop name, timestamp, note, dot-badged outcome pill, and bordered **Pending sync** or **Synced** badge (icon + color + text).
   - Includes a persistent **Simulate sync failure** switch (clearly labeled as a local fake endpoint) and a friendly empty state with a pinned **Log visit** button.

2. **Log a visit**
   - Pinned top bar (`‹ Today's visits`) and pinned bottom **Save visit** bar so both stay accessible above the keyboard on small screens.
   - **Shop name** (required, inline validation), **Outcome** dropdown with colored status dots (`Successful`, `Follow-up required`, `Unsuccessful`), and optional multiline **Note**.
   - Guards against duplicate submissions from repeated taps.
   - Saves to Room **before** scheduling any sync and navigates back only after the local write succeeds; if saving fails, form entries are preserved and an error is shown.
   - Form draft state survives configuration changes and process death via `SavedStateHandle`.

## How it works

### Architecture

Small single-module MVVM app with manual dependency wiring (`AppContainer` in `FieldLogApplication.kt`) — no Hilt, Retrofit, or unnecessary abstractions.

```mermaid
flowchart LR
    UI["Compose Screens & Components"] --> VM["ui/viewmodel/FieldLogViewModel"]
    VM -->|"TodayUiState / LogVisitUiState"| UI
    VM --> REPO["VisitRepository"]
    REPO --> DAO["VisitDao (Room Flow)"]
    DAO --> DB[("FieldLogDatabase (SQLite)")]
    VM --> SCH["SyncScheduler (WorkManager)"]
    SCH -->|"CONNECTED + backoff"| WRK["VisitSyncWorker"]
    WRK --> SYNC["SyncVisits (pure Kotlin)"]
    SYNC --> REPO
    SYNC --> SVC["VisitSyncService (FakeVisitSyncService)"]
    SCH -. "observeSyncState Flow" .-> VM
```

### Offline-first save & retry flow

```mermaid
sequenceDiagram
    actor Agent as Field Agent
    participant UI as LogVisitScreen
    participant Room as Room (SQLite)
    participant WM as WorkManager
    participant Sync as SyncVisits
    participant API as FakeVisitSyncService

    Agent->>UI: Tap "Save visit"
    UI->>Room: Insert VisitEntity (UUID, PENDING)
    Room-->>UI: Saved locally
    UI-->>Agent: Navigate back to Today's visits (UI updates via Flow)
    UI->>WM: enqueueUniqueWork (APPEND_OR_REPLACE)

    alt No network signal
        WM-->>WM: Wait for NetworkType.CONNECTED
        Note over Room,WM: Visit survives app force-stop & restart
    end

    WM->>Sync: Run VisitSyncWorker when connected
    Sync->>Room: Read pending visits (oldest first)
    Sync->>API: upload(visit, idempotencyKey = visit.id)

    alt Retryable IOException (e.g. server failure)
        API-->>Sync: throw IOException
        Sync-->>WM: Leave PENDING & return Result.retry()
        WM-->>WM: Exponential backoff (10s initial, capped at 5h)
        Agent->>WM: Optional tap on Retry icon (REPLACE if idle)
    else Acknowledged
        API-->>Sync: 200 OK (simulated)
        Sync->>Room: UPDATE syncStatus = 'SYNCED' WHERE id = :id
        Room-->>UI: Flow emits updated list & count
    end
```

### Sync status state machine

```mermaid
stateDiagram-v2
    [*] --> PENDING: Saved locally in Room
    PENDING --> RUNNING: WorkManager starts when CONNECTED
    RUNNING --> SYNCED: Upload acknowledged (status-only UPDATE)
    RUNNING --> RETRYING: IOException (Result.retry + backoff)
    RETRYING --> RUNNING: Backoff elapsed or manual Retry
    SYNCED --> [*]
```

## Project structure

```text
app/src/main/java/com/fieldlog/app/
├── FieldLogApplication.kt      # Manual AppContainer + launch-time sync check
├── MainActivity.kt             # Hosts FieldLogApp composable (edge-to-edge)
├── data/
│   ├── VisitEntity.kt          # UUID PK, shopName, outcome, note, createdAt, syncStatus + validation
│   ├── VisitDao.kt             # Reactive Flow queries + status-only markSynced UPDATE
│   ├── FieldLogDatabase.kt     # Room database (schema exported to app/schemas/)
│   └── VisitRepository.kt      # Thin repository wrapping VisitDao
├── sync/
│   ├── SyncVisits.kt           # Pure-Kotlin sync algorithm (unit-testable on JVM)
│   ├── FakeVisitSyncService.kt # Local stub + SharedPreferences-backed failure toggle
│   ├── VisitSyncWorker.kt      # CoroutineWorker returning Result.retry() on failures
│   └── SyncScheduler.kt        # WorkManager unique chain + live SyncUiState Flow
└── ui/
    ├── Theme.kt                # Deep Harbor Teal Material 3 theme + semantic status tokens
    ├── FieldLogApp.kt          # Scaffold, snackbar host, back handler, screen switching
    ├── viewmodel/
    │   └── FieldLogViewModel.kt # Exposes TodayUiState & LogVisitUiState via StateFlow
    ├── state/
    │   ├── TodayUiState.kt     # DayWindow, DST-safe dayWindow(), TodayUiState
    │   └── LogVisitUiState.kt  # LogVisitUiState + derived shopHasError
    ├── components/
    │   ├── TodayTopBar.kt      # Pinned brand bar, cloud sync pill & tonal retry button
    │   ├── SummaryCard.kt      # KPI summary card (hero, neutral, pending, failed)
    │   ├── DemoControlCard.kt  # Local sync failure simulation toggle
    │   ├── VisitCard.kt        # Monogram avatar, shop name, time, note & footer badges
    │   ├── StatusBadges.kt     # OutcomeBadge, SyncStatusBadge & outcomeVisuals()
    │   ├── EmptyVisitsCard.kt  # Friendly empty state card
    │   └── BottomActionBar.kt  # Reusable pinned bottom CTA bar with loading state
    └── screens/
        ├── TodayScreen.kt      # Today's visits screen (stateless, takes TodayUiState)
        └── LogVisitScreen.kt   # Log a visit form screen (stateless, takes LogVisitUiState)
```

### Key design choices (Room + WorkManager)

- **Room as the single source of truth:** Every visit is written locally with `PENDING` status and a stable client-generated UUID before any sync runs. Sync only updates `syncStatus = 'SYNCED'` on an existing row after acknowledgement — a failure never deletes or overwrites visit data. Reactive `Flow` queries automatically update the dashboard, and local midnight bounds handle daylight-saving transitions cleanly.
- **WorkManager for durable sync:** `VisitSyncWorker` runs with `NetworkType.CONNECTED` and capped exponential backoff (`10s` initial, capped by WorkManager at 5 hours). It survives process death and app restarts, and pending rows are checked on app launch.
  - **Save / launch (`request()`):** Uses `ExistingWorkPolicy.APPEND_OR_REPLACE` on a unique work name (`fieldlog-sync`), preventing concurrent workers while ensuring a visit saved during an in-flight worker's snapshot gets a follow-up pass.
  - **Manual retry (`retryNow()`):** If no worker is currently `RUNNING`, uses `ExistingWorkPolicy.REPLACE` to clear any sleeping backoff delay immediately (without stacking duplicate jobs). If a worker *is* `RUNNING`, it appends instead of interrupting the active upload.
  - **Live status feedback:** `SyncScheduler.observeSyncState()` maps WorkManager's `WorkInfo` Flow directly into `IDLE`, `WAITING`, `RUNNING`, or `RETRYING` so the top bar reflects real worker state with zero extra libraries or database columns.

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

*(If running offline without the UTP Gradle plugin cached, build and execute the test APK directly via `adb`:)*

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
   - Confirm the visit appears immediately as **Pending sync** and the top bar shows the amber **Pending · 1** pill with the retry sync icon button.
   - Force-stop or swipe away the app and reopen it; confirm the visit is still there.
2. **Automatic sync on reconnect**
   - Restore connectivity. WorkManager automatically runs `VisitSyncWorker`, and the top bar flips to the green **Synced** cloud-check pill.
3. **Deterministic failure and recovery**
   - Turn on **Simulate sync failure** (persisted in `SharedPreferences` across restarts).
   - Log a new visit while connected. The fake sync service throws `IOException("Simulated service failure")`; the visit remains **Pending sync**, and the top bar shows the red **Failed · 1** cloud-off pill with the retry sync icon button.
   - Turn **Simulate sync failure** off (or tap the retry icon after turning it off). `retryNow()` replaces the sleeping backoff job and the visit immediately updates to **Synced**.

## Verification performed

| Check | Result |
| --- | --- |
| JVM unit tests (`.\gradlew.bat testDebugUnitTest --offline`) | **Passed** — 10/10 (`SyncVisitsTest`: 6/6, `ValidationAndDateTest`: 4/4) |
| Debug & androidTest APK builds (`assembleDebug`, `assembleDebugAndroidTest`) | **Passed** — 0 Kotlin compiler warnings |
| Android Lint (`.\gradlew.bat lintDebug --offline`) | **Passed** — 0 errors (fixed `android:windowLightNavigationBar` API 26 issue by moving it to `values-v27/styles.xml`) |
| Room instrumented tests (`RoomPersistenceTest` via `am instrument` on Android 16 `Pixel_7` emulator) | **Passed** — 2/2 in `0.141s` (close/reopen persistence, status-only update, exclusive date range & newest-first order) |
| Live emulator end-to-end verification (`Pixel_7`, Android 16) | **Passed** — empty state, blank-shop validation, dropdown options, offline save (`Active default network: none`), `am force-stop` + cold restart persistence, auto-sync on reconnect, simulated failure pill + pending retention, immediate recovery on toggling failure off, and screenshots above captured from the running app |

*Note on Gradle UTP:* `connectedDebugAndroidTest` failed in `--offline` mode because `com.android.tools.utp:android-test-plugin-host-additional-test-output:31.12.1` was not cached; the same test APK was installed and executed directly via `adb shell am instrument`.

## Honest limitations & what I would do next

- **Fake sync service only:** `FakeVisitSyncService` simulates asynchronous upload delay and deterministic `IOException` failures locally. The app does not request `android.permission.INTERNET` and sends no data over the network.
- **No photo capture or screen recording:** Intentionally skipped to keep the submission focused on the core offline-first workflow and within the ~60-minute scope.
- **Next improvement — real authenticated backend with server-enforced idempotency:** Replace `FakeVisitSyncService` with an authenticated HTTP client (e.g., Retrofit/OkHttp with token refresh and TLS) sending each visit's stable `id` UUID as an `Idempotency-Key` header. Enforce uniqueness on that key server-side so retries after timeouts never create duplicate records, and handle permanent `4xx` errors separately from retryable `5xx`/network failures (surfacing them for user review instead of retrying indefinitely).

## AI tool acknowledgement

Built with assistance from **Codex** (initial project scaffold, core architecture, and initial tests) and **Antigravity** (build/lint verification, WorkManager manual-retry backoff fix, live top-bar sync status and retry icon, Deep Harbor Teal theme & UI polish, additional unit tests, emulator verification, screenshots, and documentation), as permitted by the assignment brief.
