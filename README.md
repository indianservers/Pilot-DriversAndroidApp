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
- Temporary local trip ID placeholder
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
  "trip_id": "LOCAL_TRIP_BUS001_20260620_154520",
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

## Temporary Trip ID

Until Phase 6 implements real trip lifecycle APIs, broadcasting uses:

```text
LOCAL_TRIP_{busId}_{yyyyMMdd_HHmmss}
```

This is a Phase 5 placeholder and must be replaced by server `trip_id` in Phase 6.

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
- Temporary trip ID

Controls:

- Enable Server Broadcasting
- Disable Server Broadcasting
- Send Location Now

Broadcasting can only be enabled after login, assigned bus, local tracking, and network readiness.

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

## Planned Future Phases

- Login
- Bus Config
- Foreground Location Tracking
- Trip Start/Stop
- Offline Sync
- Emergency Alerts
- Parent App Integration
