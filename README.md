# Indian Servers Bus Driver

Android Kotlin Driver/Bus app foundation for Indian Servers bus operations.

## Purpose

Drivers will use this app to manage bus details, bus configuration, trip status, and live bus location in later phases. Parent-facing features belong to a separate Parent App and are not part of this project.

## Phase 1 Scope

Phase 1 implements only the project foundation:

- Kotlin + Jetpack Compose app shell
- MVVM and repository structure
- Settings-based API base URL management
- DataStore Preferences persistence
- Retrofit/OkHttp networking foundation with dynamic base URL creation
- Room database placeholder
- Dashboard and Settings screens

Phase 1 did not implement login, bus config APIs, trip start/stop, foreground location tracking, notifications, offline sync, or parent app integration.

## Phase 2 Scope

Phase 2 adds driver authentication and session handling:

- Driver login using school code, username/mobile, and password
- Device metadata in login requests
- Auth DTOs and `AuthApiService`
- `AuthRepository` with login/logout handling
- DataStore-backed session metadata
- Token storage behind a `SecureStorage` abstraction
- Authenticated dashboard state
- Logout flow
- Auto-navigation based on session state

Phase 2 still does not implement bus configuration editing, trip APIs, live location tracking, foreground services, offline location sync, emergency alerts, notifications, or parent app integration.

## Architecture Overview

- `ui`: Compose screens, navigation, and ViewModels
- `data.preferences`: DataStore-backed settings persistence
- `data.repository`: Repository layer for settings operations
- `data.remote`: Retrofit, OkHttp, API service, DTOs, and interceptors
- `data.local`: Room database placeholder
- `security`: Token storage abstraction and Phase 2 placeholder implementation
- `utils`: Validation, network, device, and date/time helpers

## Package Structure

Base package: `com.indianservers.busdriver`

Key areas:

- `app`
- `data/local/dao`
- `data/local/entity`
- `data/local/database`
- `data/preferences`
- `data/remote/api`
- `data/remote/dto`
- `data/remote/interceptor`
- `data/remote/network`
- `data/repository`
- `domain/model`
- `domain/usecase`
- `ui/main`
- `ui/dashboard`
- `ui/settings`
- `ui/components`
- `utils`
- `security`

## API URL Settings

Default API base URL:

```text
https://indianservers.com/busapi/
```

The API base URL is stored in DataStore Preferences under the app settings store. If no URL has been saved, the app uses the default URL.

The Settings screen lets a driver or tester:

- View the current saved URL
- Edit the API base URL
- Save a valid URL
- Reset to the default URL

Validation rules:

- URL cannot be empty
- URL must start with `http://` or `https://`
- URL must parse as a valid URI with a host
- URL is normalized to end with `/`
- HTTP is allowed for local testing

Allowed examples:

```text
http://10.0.2.2:8000/busapi/
http://192.168.1.10:8000/busapi/
https://indianservers.com/busapi/
```

## Dynamic Networking

`DynamicRetrofitFactory` reads the current `baseUrlFlow` value from `SettingsPreferences` when creating Retrofit. Auth and future repositories create services from this factory, so API calls use the saved Settings URL without hardcoding a mutable server URL.

`AuthInterceptor` adds common request headers:

- `Accept: application/json`
- `X-App-Version`
- `X-Device-Id`
- `X-Device-Model`
- `Authorization: Bearer <token>` when a token is available

## Login API

Login endpoint:

```text
POST v1/driver/login
```

Logout endpoint:

```text
POST v1/driver/logout
```

The login request includes:

- `school_code`
- `username`
- `password`
- `device_id`
- `device_model`
- `app_version`

The saved Settings API URL is used for login and logout.

## Session Storage

Session metadata is stored in DataStore Preferences:

- Login state
- School code
- Driver profile
- First assigned bus as the active bus

Access and refresh tokens are stored through `SecureStorage`. Phase 2 uses `DataStoreSecureStoragePlaceholder` with a TODO to replace it before production:

```text
Replace with Android Keystore-backed EncryptedSharedPreferences before production release.
```

## Authenticated Dashboard

After successful login, the dashboard shows:

- Login status
- Driver name and mobile
- School code
- Assigned bus number
- Route name
- Active API base URL
- Tracking placeholder text

If no bus is assigned, the dashboard shows a safe message and does not crash.

## Logout Behavior

Logout calls the remote logout endpoint when possible, then clears the local session even if the server call fails. When the local session clears, navigation returns to the Login screen.

## Testing Phase 1

1. Launch the app.
2. If no session exists, confirm the Login screen appears.
3. Open Settings.
4. Confirm the current API URL is visible.
5. Enter a valid URL and save it.
6. Confirm a success message appears.
7. Enter an invalid URL and confirm an error appears.
8. Save a URL without a trailing slash and confirm it is stored with `/`.
9. Reset to default and confirm the default URL appears.
10. Restart the app and confirm the saved URL persists.
11. Return to Login and confirm Settings remains accessible before authentication.

## Testing Phase 2

1. Launch the app.
2. If no session exists, confirm Login appears.
3. Confirm Settings opens before login.
4. Save a test API URL and confirm login uses it.
5. Confirm empty login fields disable the Login button.
6. Login request includes school code, username, password, device ID, device model, and app version.
7. Successful login saves the session.
8. Dashboard shows driver name, school code, assigned bus, route name, and active API URL.
9. Restart the app and confirm the session persists.
10. Logout and confirm Login appears.
11. Wrong credentials show a friendly error.
12. Server unavailable shows a friendly error.
13. A login response with no assigned bus does not crash the app.
14. Changing the URL in Settings affects future login/API calls.

## Known Limitations

- Token refresh is not implemented yet.
- 401 handling clears local authenticated state where Phase 2 auth calls encounter it.
- Token storage currently uses a DataStore placeholder, not Android Keystore-backed encryption.
- Multiple assigned buses are not selectable yet; Phase 2 stores the first assigned bus as active.
- Room code generation uses KSP. This AGP 9 built-in Kotlin template also requires `android.disallowKotlinSourceSets=false` so KSP-generated Room sources are accepted.

## Phase 3 Scope

Phase 3 adds authenticated assigned-bus configuration:

- Bus Configuration screen
- Bus Config ViewModel and Repository
- Bus Config API DTOs and Retrofit service
- Domain models for bus config and server-controlled tracking config
- Room entity and DAO for cached bus configuration
- Dashboard upgrade showing cached bus/tracking settings
- Refresh from server with cache fallback
- Save/update bus configuration to backend
- Validation for editable bus and tracking fields

Phase 3 does not implement live location tracking, foreground service, trip start/stop APIs, offline location queue, emergency alerts, push notifications, parent app features, or location broadcasting.

## Bus Config APIs

All endpoints use the active API base URL saved from Settings and the Phase 2 authenticated OkHttp headers.

```text
GET  v1/driver/bus-config?bus_id=BUS001
POST v1/driver/bus-config/update
```

The update request includes bus identity, editable bus details, trip enable flags, and server-controlled tracking parameters.

## Local Bus Config Cache

Phase 3 adds:

- `BusConfigEntity`
- `BusConfigDao`
- `BusDriverDatabase` version `2`

The cache stores one bus config row per `busId`, including helper details, emergency contact, trip flags, and tracking config. Refresh saves successful server responses locally. If refresh fails and cache exists, the app can continue showing the cached bus configuration.

## Server-Controlled Tracking Config

Live tracking is not implemented in Phase 3. This phase only prepares the future tracking configuration model and cache:

- Location update interval
- Minimum distance
- Stationary update interval
- Heartbeat interval
- Tracking mode

Server-provided tracking config overrides local defaults. Future location throttling phases can read `TrackingConfig` from cached `BusConfig`.

## Bus Config Validation

Save validation checks:

- Bus number is required
- Capacity must be between 1 and 100 when provided
- Helper mobile and emergency contact need at least 10 digits when provided
- Location interval must be 3 to 60 seconds
- Minimum distance must be 5 to 100 meters
- Stationary interval must be 15 to 300 seconds
- Heartbeat interval must be 30 to 300 seconds
- At least one of morning or evening trip must be enabled

## Testing Phase 3

1. Launch the app.
2. Confirm login still works.
3. Confirm Settings API URL still saves and is used.
4. Confirm Dashboard shows authenticated driver information.
5. Confirm Dashboard has a Bus Configuration button.
6. Open Bus Configuration while logged in.
7. Confirm assigned bus fields are shown.
8. Refresh and verify `GET v1/driver/bus-config` uses the saved base URL.
9. Confirm Authorization and device headers are attached.
10. Confirm successful server response maps to dashboard fields.
11. Edit fields and confirm unsaved changes appears.
12. Try invalid capacity and confirm validation error.
13. Save and verify `POST v1/driver/bus-config/update` is called.
14. Confirm successful save updates local cache and dashboard.
15. Confirm no assigned bus shows a clear message and does not crash.
16. Logout and confirm session clears back to Login.

## Phase 4 Scope

Phase 4 prepares the Driver App for live location tracking without sending any location to the backend.

Implemented:

- Runtime location and notification permission flow
- Location Permission screen
- GPS/location provider status checks
- Foreground location service foundation
- Fused Location Provider local updates
- Persistent tracking notification with stop action
- Local tracking state in DataStore
- Last known valid location persistence
- Raw GPS validation before saving local state
- Dashboard tracking controls and live location preview
- Battery and network status display

Phase 4 does not send location to server. It only collects validated live location locally and displays it in the Driver App.

## Phase 4 Permissions

Manifest permissions:

- `ACCESS_FINE_LOCATION`
- `ACCESS_COARSE_LOCATION`
- `FOREGROUND_SERVICE`
- `FOREGROUND_SERVICE_LOCATION`
- `POST_NOTIFICATIONS`

The app does not request background location in Phase 4.

## Foreground Service

`LocationForegroundService` runs while local tracking is active. It starts a persistent notification immediately, collects local device location updates through Fused Location Provider, emits raw locations to `LocationUpdateManager`, and removes callbacks when tracking stops or the service is destroyed.

Notification text states that tracking is active locally and server broadcasting will be enabled in the next phase.

## Local Tracking State

`TrackingStatePreferences` stores:

- Whether local tracking was active
- Last started/stopped timestamps
- Last known latitude/longitude
- Last known accuracy
- Last known recorded time

On app restart, the dashboard can show that local tracking was active earlier. The app does not silently restart the service; the driver can tap Start Local Tracking to resume.

## Location Validation

Locations are rejected when:

- Latitude is outside `-90..90`
- Longitude is outside `-180..180`
- Coordinates are `0.0, 0.0`
- Accuracy is missing or above 100 meters
- Location is older than 2 minutes
- Speed is above 33.33 m/s, roughly 120 km/h
- Provider is missing and accuracy is poor
- Mock location appears in release builds when mock locations are not allowed

Debug builds allow mock locations but surface a warning message.

## Testing Phase 4

1. Launch the app.
2. Confirm login still works.
3. Confirm Settings API URL still works.
4. Confirm Bus Config still works.
5. Confirm Dashboard shows location permission status.
6. Confirm Dashboard shows GPS status.
7. Open Location Permission screen.
8. Grant or deny permission and verify the message.
9. Disable GPS and confirm warning/status.
10. Use Open Location Settings.
11. Confirm Start Local Tracking is disabled until permission, notification permission, login, assigned bus, and GPS are ready.
12. Start Local Tracking.
13. Confirm persistent notification appears.
14. Stop from the notification or dashboard.
15. Confirm latitude/longitude appears after valid updates.
16. Confirm poor accuracy locations are rejected.
17. Restart app and confirm last known valid location persists.
18. Confirm no location API request is sent.
19. Logout and confirm session clears.

## Phase 4 Known Limitations

- No backend location broadcasting yet.
- No smart throttling beyond the local Fused Location request defaults.
- No offline queue.
- No trip start/stop lifecycle.
- No boot receiver or silent service restart.
- Cached Phase 3 tracking config is modeled and displayed; the Phase 4 service uses conservative default request intervals until Phase 5 ties service throttling to server config.

## Phase 5 Scope

Phase 5 adds smart backend broadcasting for validated locations from the Phase 4 local tracking pipeline.

Implemented:

- Compact authenticated location update API
- Smart throttling before network send
- Monotonic persisted sequence numbers
- Real server `trip_id` from the trip lifecycle API
- Server acknowledgement persistence
- Last sent location state
- Broadcast enable/disable controls
- Manual Send Location Now action
- Server-driven tracking config cache updates
- Dashboard broadcasting status and counters
- Pure JVM unit tests for `LocationThrottler`

Phase 5 does not implement trip start/stop APIs, offline queue, batch sync, emergency alerts, parent app, route deviation, WebSocket/SSE/MQTT, or historical route upload.

## Location Broadcast API

Endpoint:

```text
POST v1/bus/location/update
```

Payload is compact and sent once per bus per throttled interval:

```json
{
  "school_code": "ABC123",
  "bus_id": "BUS001",
  "route_id": "ROUTE01",
  "driver_id": "D001",
  "trip_id": "TRIP_SERVER_12345",
  "latitude": 16.5062,
  "longitude": 80.648,
  "accuracy": 12.5,
  "speed": 8.2,
  "bearing": 180.0,
  "altitude": 25.0,
  "recorded_at": "2026-06-20T10:15:20Z",
  "sequence_no": 112,
  "battery_percent": 76,
  "network_type": "MOBILE",
  "status": "moving",
  "source": "driver_android_app"
}
```

All sends use the saved Settings API URL and Phase 2 authenticated headers.

## Smart Throttling

`LocationThrottler` decides whether to send. It never sends invalid locations and avoids sending every raw GPS callback.

It sends when:

- First valid location arrives
- Distance threshold is reached
- Time interval is reached
- Accuracy improves significantly
- High-frequency or emergency mode allows faster sends
- Manual force-send is requested for a valid location

It does not send when:

- Broadcasting is disabled
- Network is offline
- Location is invalid or poor accuracy
- Distance and interval thresholds are not reached

Stationary locations use `stationaryUpdateIntervalSeconds`. Low-power mode increases interval/distance; high-frequency mode lowers them; emergency mode sends quickly with duplicate protection.

## Sequence And Ack

`BroadcastStatePreferences` persists sequence numbers so they continue across app restarts for the active temporary trip. Successful responses save:

- Accepted sequence number
- Server time
- Last sent location
- Total sent count

Failures save:

- Last failure message
- Total failed count

Failed updates are not queued in Phase 5. Offline queue and batch sync are planned for Phase 7.

## Phase 6 Trip Lifecycle

Phase 6 adds server-confirmed trip lifecycle management:

```text
POST v1/trip/start
POST v1/trip/pause
POST v1/trip/resume
POST v1/trip/stop
```

Starting a trip requires the server to return a non-empty `trip_id`. The app stores the active trip locally in Room and uses only that server `trip_id` for normal location broadcasting.

Pause disables broadcasting. Resume re-enables broadcasting only when it was enabled before pause and local tracking is still active. Stop disables broadcasting, stops local tracking, clears broadcast state, and marks the trip stopped locally.

Broadcasting will not send when there is no active RUNNING trip with a server trip ID. Offline queue, batch sync, emergency alerts, parent app features, and route history upload remain outside Phase 6.

## Server-Driven Config

If the location update response returns updated tracking config values, the app updates cached bus tracking config while preserving other bus config fields. Invalid server values are ignored by validation.

## Dashboard Broadcasting Controls

Dashboard now shows:

- Broadcasting enabled/disabled
- Broadcast status
- Last throttling decision
- Last sent location and time
- Last ack sequence/server time
- Current sequence number
- Total sent/failed counts
- Last failure
- Server trip ID

Controls:

- Enable Server Broadcasting
- Disable Server Broadcasting
- Send Location Now

Broadcasting can only be enabled after login, assigned bus, local tracking, network readiness, and an active RUNNING server-confirmed trip.

## Backend Scalability Notes

- Driver App sends one update per bus per interval.
- It never sends updates directly to parents.
- Parent App should read from server-side latest-location cache.
- Backend should store latest location separately from historical route data.
- For 100 buses, a 5-second interval is about 20 updates/second.
- For 100 buses, a 10-second interval is about 10 updates/second.
- Parent App should not poll SQL every second for every parent.
- Preferred parent delivery: WebSocket, SSE, MQTT, route-level subscription, or cached latest-location endpoint fallback.
- `sequence_no` lets the backend deduplicate and ignore stale updates.
- Server can return throttling values to reduce load dynamically.

## Testing Phase 5

1. Launch the app.
2. Confirm login still works.
3. Confirm Settings API URL still works.
4. Confirm Bus Config still works.
5. Start local tracking.
6. Confirm Dashboard shows Server Broadcasting.
7. Confirm broadcasting cannot enable before local tracking starts.
8. Enable broadcasting after local tracking starts.
9. Confirm first valid location sends.
10. Confirm duplicate locations are throttled.
11. Confirm distance/time thresholds trigger sends.
12. Use Send Location Now.
13. Disable network and confirm no API call is made.
14. Confirm server ack sequence and server time appear.
15. Confirm sequence numbers increment and persist.
16. Confirm server-returned config updates dashboard tracking config.
17. Confirm logout disables/clears broadcasting state.
18. Confirm no trip lifecycle or offline queue APIs were added.

## Phase 6 Scope

Phase 6 replaces normal Phase 5 temporary trip IDs with a real server-generated `trip_id`.

Implemented:

- Trip lifecycle APIs for start, pause, resume, and stop
- Trip DTOs, domain models, repository, use cases, and pure `TripStateMachine`
- Room `TripEntity` and `TripDao` with `BusDriverDatabase` version `3`
- Start Trip screen with trip type selection and readiness validation
- Dashboard Trip Management section and pause/resume/stop controls
- Active trip restoration from Room after app restart
- Server-provided tracking config update from start-trip response
- Broadcast integration requiring an active RUNNING trip with server `trip_id`

Phase 6 does not implement offline trip action queue, offline location queue, batch sync, emergency alerts, route deviation, student pickup/drop, push notifications, parent app features, or payments/attendance.

## Trip Lifecycle APIs

All trip APIs use the saved Settings API URL through `DynamicRetrofitFactory` and authenticated Phase 2 headers.

```text
POST v1/trip/start
POST v1/trip/pause
POST v1/trip/resume
POST v1/trip/stop
```

Start trip requires a successful server response with a non-blank `trip_id`. If the server does not return `trip_id`, the local trip is marked `FAILED` and broadcasting cannot start.

Pause disables server broadcasting. Resume restores RUNNING state and can re-enable broadcasting only if broadcasting was enabled before pause and local tracking is still active. Stop requires server confirmation, then disables broadcasting, stops local tracking, clears broadcast state, and preserves the stopped trip record.

HTTP 401 responses clear the authenticated session and disable/clear broadcast state.

## Trip State Persistence

`TripEntity` stores the local trip row, server trip ID, bus/route/driver identity, trip type, lifecycle status, timestamps, start/end locations, and optional total distance.

Active trips are those in:

```text
STARTING, RUNNING, PAUSING, PAUSED, RESUMING, STOPPING
```

The dashboard observes the active trip from Room, so RUNNING or PAUSED state can be restored after app restart.

## Trip State Machine

Allowed transitions:

```text
NOT_STARTED -> STARTING
STARTING -> RUNNING
STARTING -> FAILED
RUNNING -> PAUSING
PAUSING -> PAUSED
PAUSING -> FAILED
PAUSED -> RESUMING
RESUMING -> RUNNING
RESUMING -> FAILED
RUNNING -> STOPPING
PAUSED -> STOPPING
STOPPING -> STOPPED
STOPPING -> FAILED
FAILED -> NOT_STARTED
```

Invalid transitions are blocked: start while RUNNING or PAUSED, pause when not RUNNING, resume when not PAUSED, stop when NOT_STARTED or STOPPED, and broadcast when no active server trip ID exists.

## Phase 6 Broadcast Rules

Normal location broadcasting now uses only the server `trip_id` saved on successful start trip. `LocationBroadcastRepository` refuses to send when:

- No active trip exists
- The active trip has no server trip ID
- The active trip is not RUNNING
- Local tracking is inactive
- Network is offline

Starting a real trip resets sequence state for that server trip. Pause and stop disable broadcasting. Temporary `LOCAL_TRIP_*` IDs remain only as old preference helper code and are not used for normal Phase 6 broadcasting.

## Testing Phase 6

1. Login and confirm Settings API URL still applies.
2. Confirm Bus Config and local tracking still work.
3. Open Dashboard and confirm Trip Management appears.
4. Open Start Trip, select Morning/Evening/Special, and start a trip.
5. Confirm `/v1/trip/start` includes school, bus, route, driver, trip type, location, timestamp, and device ID.
6. Confirm start fails if server does not return `trip_id`.
7. Confirm successful start saves the server trip ID and dashboard shows RUNNING.
8. Enable server broadcasting and confirm location updates use the real server trip ID.
9. Pause trip and confirm `/v1/trip/pause` is called and broadcasting disables.
10. Resume trip and confirm `/v1/trip/resume` is called.
11. Stop trip and confirm `/v1/trip/stop` is called, broadcasting disables, and local tracking stops.
12. Restart the app during RUNNING or PAUSED and confirm active trip state restores.
13. Confirm invalid transitions are blocked.
14. Confirm HTTP 401 clears the session.

## Phase 6 Known Limitations

- No offline trip action queue yet.
- If stop trip API fails, the trip remains active locally.
- No batch location sync yet.
- No emergency alerts yet.
- No parent app yet.
- Total distance may be null until historical location queue is implemented in a later phase.

## Phase 7 Scope

Phase 7 adds reliable offline location sync for weak or unavailable internet while preserving the Phase 5 smart throttling and Phase 6 real server `trip_id` rules.

Implemented:

- Room `location_updates` queue for throttling-approved failed/offline location payloads
- Room `sync_logs` table for batch sync results
- Batch location sync API integration
- `LocationQueueRepository` and `SyncRepository`
- WorkManager `LocationSyncWorker`
- Network-constrained one-time and periodic sync scheduling
- Retry count handling with exponential WorkManager backoff
- Dashboard Offline Sync section
- Manual Sync Pending Now action
- Cleanup for old synced and terminal failed/rejected records

Phase 7 does not implement emergency alerts, parent app features, student attendance/pickup/drop, push notifications, route deviation, WebSocket/SSE/MQTT, offline trip action queue, or a full historical route viewer.

## Offline Queue Tables

Phase 7 updates `BusDriverDatabase` to version `4` with:

- `LocationUpdateEntity` in `location_updates`
- `SyncLogEntity` in `sync_logs`

Queued records include school, bus, route, driver, real server trip ID, compact location fields, recorded time, sequence number, battery/network status, movement status, sync status, retry count, and last error. A unique index on `tripId + sequenceNo` prevents duplicate queued payloads.

Debug builds still use destructive migration through the current Room builder. This remains acceptable for the current staged development flow and should be replaced with explicit migrations before production release.

## Batch Location Sync API

Endpoint:

```text
POST v1/bus/location/batch-update
```

The request sends one trip per batch:

```json
{
  "school_code": "ABC123",
  "bus_id": "BUS001",
  "route_id": "ROUTE01",
  "driver_id": "D001",
  "trip_id": "TRIP20260620001",
  "updates": [
    {
      "sequence_no": 101,
      "latitude": 16.5062,
      "longitude": 80.648,
      "accuracy": 12.5,
      "speed": 8.2,
      "bearing": 180.0,
      "altitude": 25.0,
      "recorded_at": "2026-06-20T10:15:20Z",
      "battery_percent": 76,
      "network_type": "MOBILE",
      "status": "moving",
      "source": "driver_android_app"
    }
  ]
}
```

If `accepted_sequence_numbers` is missing from a successful response, the batch is treated as ambiguous and marked failed with:

```text
Server did not return accepted sequence numbers.
```

Accepted sequence numbers become `SYNCED`, rejected sequence numbers become `REJECTED`, and unacknowledged sequence numbers become `FAILED`.

## Phase 7 Sync Behavior

The app queues only valid, throttling-approved payloads selected for sending. It does not upload every raw GPS point.

Queueing happens only when:

- A trip exists
- The trip has a real server `trip_id`
- Trip status is `RUNNING`
- The location passed Phase 4 validation
- The Phase 5 throttler selected the location for send
- Network is unavailable, server is unavailable, or a retryable server response occurs

Queueing does not happen when the trip is PAUSED, STOPPED, missing a server trip ID, the user is logged out, or the single-send response is a permanent validation rejection.

WorkManager sync uses a connected-network constraint. One-time sync is scheduled when a record is queued, and periodic sync runs every 15 minutes as a fallback. Batch size is capped at 50 records and a batch never mixes multiple `trip_id` values.

## Retry And Cleanup

Defaults:

- Batch size: 50
- Max retry count: 5
- WorkManager backoff: 30 seconds, 1 minute, 5 minutes, 15 minutes, 30 minutes
- Delete `SYNCED` records older than 7 days
- Delete terminal `FAILED` or `REJECTED` records older than 30 days after max retries
- Delete sync logs older than 30 days

Pending records are not automatically deleted during cleanup.

## Dashboard Offline Sync

Dashboard now shows:

- Pending locations
- Syncing count
- Failed count
- Rejected count
- Last sync time
- Last sync message
- Sync Pending Now button
- Cleanup Synced button

Manual sync is enabled only when pending or failed records exist and network is connected.

## Low-RAM Server Notes

Phase 7 sends compact batches of 25 to 50 records and relies on `trip_id + sequence_no` for backend deduplication. It does not send full route history repeatedly.

For large parent traffic, live parent views should read from a latest-location cache. Parent traffic should not poll the same location history table used for driver reliability sync.

## Testing Phase 7

1. Launch the app and confirm login still works.
2. Confirm Settings API URL still applies.
3. Confirm Bus Config, trip start/stop, local tracking, and smart broadcasting still work.
4. Start a server-confirmed trip and enable local tracking/broadcasting.
5. Disable internet during a RUNNING trip.
6. Confirm throttling-approved locations are queued.
7. Confirm Dashboard pending count increases.
8. Restore internet and use Sync Pending Now.
9. Confirm `POST v1/bus/location/batch-update` sends a compact payload with the real server trip ID.
10. Confirm accepted records become `SYNCED`.
11. Confirm rejected records become `REJECTED`.
12. Confirm unacknowledged records become `FAILED`.
13. Confirm retry count increments on failed sync.
14. Confirm records are not retried past max retry count.
15. Confirm app restart preserves pending records.
16. Confirm no records are queued while trip is PAUSED, STOPPED, missing server trip ID, or logged out.
17. Confirm HTTP 401 clears session as designed.

## Phase 7 Known Limitations

- Emergency alerts are not implemented yet.
- Offline trip action queue is not implemented.
- If trip stop fails offline, the driver must retry after network returns.
- Parent App is not implemented.
- Route deviation is not implemented.
- Full route history viewer is not implemented.

## Phase 8 Scope

Phase 8 hardens API contracts, adds server health diagnostics, and documents the backend expectations for 100 active buses, 10,000 parent users, and a low-RAM server deployment.

Implemented:

- `GET v1/health` health check API
- Settings screen Test Server Connection action
- Dashboard API / Server Status card
- Protected Diagnostics screen
- DataStore-backed diagnostics persistence
- Centralized API timeout policy
- Lightweight API diagnostics interceptor
- API error normalization
- HTTP 429 rate-limit handling in core repositories
- Server-driven tracking config validation hardening
- Payload size estimation utilities
- API contract documentation
- Server scalability guide
- Phase 8 scalability audit

Phase 8 does not implement emergency alerts, Parent App, route deviation, push notifications, server-side code, WebSocket, MQTT, SSE, or student pickup/drop features.

## Health Check API

Endpoint:

```text
GET v1/health
```

The health check uses the active API base URL saved in Settings. It uses a short timeout and does not block app usage if the backend does not expose the endpoint yet.

Successful responses can include:

- server time
- API version
- environment
- recommended location interval
- minimum distance
- batch size
- max retry count
- parent delivery mode
- latest-location cache flag
- rate-limit information

## Diagnostics

Settings now includes a Server Connection Test section available before login.

Dashboard now includes a compact API / Server Status card with:

- health status
- last checked time
- latency
- latest health message
- Diagnostics button
- Test Server button

The Diagnostics screen is available from Dashboard after login and shows support-safe details only. It does not expose access tokens, refresh tokens, passwords, or Authorization headers.

## API Error And Timeout Policy

`ApiErrorParser` normalizes HTTP and network failures into user-friendly messages. HTTP 429 is recognized as rate limited and reported as:

```text
Server rate limit reached. App will retry later.
```

Timeout defaults:

- connect: 10 seconds
- read: 15 seconds
- write: 15 seconds
- health check: 5 seconds
- batch sync expectation: 20 seconds
- max error body read: 16 KB

## Server Scalability Documentation

Phase 8 adds:

- `docs/API_CONTRACT.md`
- `docs/SERVER_SCALABILITY_GUIDE.md`
- `docs/PHASE_08_SCALABILITY_AUDIT.md`

The documented backend model keeps driver updates compact, stores latest bus location in a lightweight cache/table, deduplicates by `trip_id + sequence_no`, and avoids parent polling against heavy history tables.

For a 2GB RAM server:

- 100 buses at 5-second intervals is about 20 updates/sec.
- 100 buses at 10-second intervals is about 10 updates/sec.
- Parent live view should use cache or push channels, not per-parent SQL polling.

## Testing Phase 8

1. Launch the app.
2. Confirm login still works.
3. Confirm Settings API URL still saves.
4. Use Test Server Connection from Settings.
5. Confirm invalid URL does not run health check.
6. Confirm health check uses the saved dynamic API URL.
7. Confirm Dashboard shows API health summary.
8. Open Diagnostics from Dashboard.
9. Confirm Diagnostics does not show tokens or passwords.
10. Confirm health success shows server time/version/environment.
11. Confirm health failure shows a friendly error.
12. Confirm HTTP 429 is recognized as rate limited.
13. Confirm location broadcasting, offline queue, batch sync, trip lifecycle, and bus config still work.
14. Review the new docs files.

## Phase 8 Known Limitations

- Emergency alerts are not implemented yet.
- Parent App is not implemented.
- Route deviation is not implemented.
- Push notification integration is not implemented.
- Server-side code is not implemented in this repository.
- Diagnostics must remain support-safe as future data is added.

## Phase 9 Scope

Phase 9 adds driver safety workflows, offline safety event persistence, driver/admin messages, and basic admin controls.

Implemented:

- Safety / Emergency screen
- Emergency alert API
- Bus status update API
- Safety event Room queue
- Safety event WorkManager sync
- Critical-first safety retry ordering
- Dashboard Safety/Admin card
- Latest driver/admin message API
- Admin controls for force logout, disabling broadcasting, tracking config override, inactive bus notice, and show message
- Offline safety queue separate from offline location queue
- Manual emergency location refresh when broadcasting is active
- Safety validation and duplicate rapid alert protection

Phase 9 does not implement Parent App, student attendance, route deviation detection, WebSocket chat, FCM push notifications, live admin chat, or hardware panic button support.

## Safety Events

Emergency endpoint:

```text
POST v1/bus/emergency
```

Status endpoint:

```text
POST v1/bus/status/update
```

Safety event types:

- breakdown
- accident
- traffic delay
- medical
- route blocked
- police check
- weather delay
- other

Emergency events bypass normal location throttling but do not bypass validation. If a last known valid location exists, it is attached. If location is unavailable, the Safety screen warns that the event will be sent without coordinates.

Offline events are saved to the `safety_events` table and synced later. They are not stored in the location update queue.

## Driver/Admin Messages

Endpoint:

```text
GET v1/driver/messages/latest
```

The app fetches the latest message at low frequency from Dashboard. This is not a chat system and does not use WebSocket or push notifications.

Supported admin controls:

- force logout
- disable broadcasting
- update tracking config
- mark bus inactive
- show message

Tracking config overrides are validated before being cached.

## Testing Phase 9

1. Launch the app.
2. Confirm login, Settings, Bus Config, trip lifecycle, broadcasting, offline queue, and diagnostics still work.
3. Confirm Dashboard shows Safety/Admin card.
4. Open Safety / Emergency while logged in.
5. Select an emergency type and send.
6. Confirm Other requires a message.
7. Confirm accident/medical shows confirmation.
8. Turn off internet and send an event.
9. Confirm pending safety count increases.
10. Restore internet and sync pending safety events.
11. Fetch latest admin message from Dashboard.
12. Confirm admin message is cached.
13. Confirm disable broadcasting admin control disables server broadcasting.
14. Confirm tracking override rejects invalid values.
15. Confirm dynamic API URL is still used.

## Phase 9 Known Limitations

- No Parent App.
- No FCM push notifications.
- No live admin chat.
- No route deviation detection.
- No student pickup/drop.
- No hardware panic button.
- Driver messages are polled at low frequency, not real-time WebSocket.

## Phase 10 Final QA And Release Readiness

Phase 10 hardens the Driver App for internal pilot release.

Implemented:

- Release BuildConfig fields for default API URL, mock-location policy, verbose logging, debug diagnostics, and app environment
- Release R8/resource shrinking configuration and focused ProGuard rules for Retrofit, Gson DTOs, Room, and WorkManager
- Safe logging utility that redacts tokens, passwords, Authorization headers, and precise coordinates
- Production readiness checker utility for support-safe local diagnostics
- Release HTTP URL warning while preserving editable API URL support
- Expanded unit tests for validation, throttling, trip state transitions, retry delays, location validation, safety validation, payload sizing, and API error parsing
- Instrumentation/UI test scaffolds for login, settings, dashboard, bus config, trip, safety, diagnostics, and foreground-service permission flows
- Final QA, security, privacy, performance, battery, network, release, and production certification documentation

Phase 10 does not add Parent App, server-side code, push notifications, geofencing, student attendance, route deviation AI, WebSocket/MQTT clients, or new major driver features.

## Current Architecture

- Jetpack Compose UI with MVVM ViewModels
- Repository layer for settings, auth, bus config, trips, location broadcasting, offline sync, diagnostics, safety, and driver messages
- Retrofit/OkHttp with dynamic base URL from Settings
- Room cache/queues for bus config, trips, location sync, safety events, and driver messages
- DataStore for settings, session metadata, tracking state, broadcast state, and diagnostics
- WorkManager for offline location and safety sync
- Foreground service for active location tracking

## Build Commands

From the repository root:

```bash
./gradlew clean
./gradlew assembleDebug
./gradlew test
./gradlew lint
./gradlew assembleRelease
```

On Windows PowerShell:

```powershell
.\gradlew.bat clean
.\gradlew.bat assembleDebug
.\gradlew.bat test
.\gradlew.bat lint
.\gradlew.bat assembleRelease
```

## Release Notes

- App label: `Indian Servers Bus Driver`
- Namespace/applicationId: `com.indianservers.busdriver`
- Version: `1.0.0` (`versionCode` 1)
- Default API URL: `https://indianservers.com/busapi/`
- API URL remains editable in both debug and release builds
- Release disables verbose logging and mock locations
- Signing must be configured with local/CI secrets; no keystore is committed

## Final Known Limitations

- Token storage still uses `DataStoreSecureStoragePlaceholder`; migrate to Android Keystore-backed encrypted storage before broad production.
- Backend server and Parent App are not included in this repository.
- Push notifications, route deviation, student pickup/drop, admin chat, and background location are not implemented.
- Instrumentation tests are scaffolds until a fake DI/test harness is added.
- Release signing and real backend/device QA must be completed per `docs/PHASE_10_RELEASE_CHECKLIST.md`.

## Final Recommendation

The Driver App is ready for internal pilot testing. Limited school deployment should wait for keystore-backed token storage, signed release setup, backend endpoint validation, Play Store privacy policy, and field testing on target driver devices.
