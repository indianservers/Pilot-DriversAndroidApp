# Manual QA Checklist

Scope: Indian Servers Bus Driver App only. Parent App and backend implementation are outside this repository.

## Fresh Install
- PASS: App installs and opens to Login when no session exists.
- Verify app label is `Indian Servers Bus Driver`.
- Verify no background location permission prompt appears.

## Settings URL
- Save `https://indianservers.com/busapi/`.
- Save a local HTTP test URL if needed.
- Confirm malformed URLs show validation errors.
- Confirm Reset restores the default URL.

## Health Check
- Run Test Server Connection from Settings.
- Run Health Check from Diagnostics after login.
- Confirm failures are friendly and do not expose tokens.

## Login
- Empty fields must not login.
- Successful login saves session and assigned bus.
- Wrong credentials show a safe error.
- 401 clears session.

## Bus Config
- Open Bus Configuration after login.
- Refresh from server.
- Save valid edits.
- Confirm invalid capacity and invalid tracking config are rejected.

## Permissions
- Grant/deny fine or coarse location.
- Verify Android 13 notification permission handling.
- Verify GPS disabled warning.

## Start Trip
- Start requires login, assigned bus, permission, GPS, and no active trip.
- Server must return a real `trip_id`.

## Local Tracking
- Start tracking only when permission/GPS requirements are met.
- Confirm persistent notification appears.
- Stop from dashboard and notification.

## Server Broadcasting
- Enable only during RUNNING trip.
- Confirm first valid location sends.
- Confirm throttling blocks duplicate nearby locations.
- Confirm Send Location Now sends one valid forced update.

## Offline Location Queue
- Disable network during RUNNING trip.
- Confirm throttling-approved updates queue.
- Restart app and confirm pending count persists.

## Batch Sync
- Restore network.
- Run Sync Pending Now.
- Confirm accepted records mark synced and failed/rejected records retain retry metadata.

## Pause/Resume/Stop Trip
- Pause disables broadcasting.
- Resume restores allowed broadcasting.
- Stop disables broadcasting and stops local tracking.

## Emergency Alerts
- Open Safety / Emergency.
- Accident and medical require confirmation.
- Other requires a message.
- Event includes bus/driver/trip and last known location where available.

## Safety Offline Queue
- Disable network and send emergency.
- Confirm pending safety count increases.
- Restore network and sync.

## Driver Messages
- Fetch latest driver message.
- Confirm admin notices show on Dashboard without exposing tokens.

## Admin Controls
- Force logout clears session.
- Disable broadcasting turns off server broadcasting.
- Tracking config override accepts only validated values.

## Logout
- Logout clears session and returns to Login.
- Pending offline records must not crash workers after logout.

## App Restart
- Confirm session/trip/queue state restores safely.
- Confirm no silent background tracking starts without driver action.

## Low Battery / Network Conditions
- Verify low-power tracking config reduces sends.
- Verify WorkManager waits for network.
- Verify no tight retry loops.

## Release Build Smoke Test
- Install release build signed with a test/internal keystore.
- Confirm verbose logs are disabled.
- Confirm HTTP URL warning appears in release.
