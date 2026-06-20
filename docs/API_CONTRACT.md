# Indian Servers Bus Driver API Contract

This document lists the backend endpoints used by the Driver App through Phase 8. All endpoints use the API base URL saved in the app Settings screen.

## Common Headers

- `Accept: application/json`
- `Authorization: Bearer TOKEN` when authenticated
- `X-App-Version`
- `X-Device-Id`
- `X-Device-Model`

The Driver App must never log authorization tokens or passwords.

## Common Error Shape

```json
{
  "success": false,
  "message": "Error message",
  "error": "ERROR_CODE"
}
```

Recommended rate-limit response:

```json
{
  "success": false,
  "message": "Rate limit reached",
  "error": "RATE_LIMITED",
  "reset_after_seconds": 30
}
```

## Authentication

### `POST /v1/driver/login`

Purpose: Authenticate driver and return session tokens plus assigned buses.

Auth: Not required.

Request: `school_code`, `username`, `password`, `device_id`, `device_model`, `app_version`.

Response: `success`, `message`, `token`, `refresh_token`, `driver`, `assigned_buses`.

Errors: Invalid credentials, rate limit, server unavailable.

### `POST /v1/driver/logout`

Purpose: End driver session for the active device.

Auth: Required when token exists.

Request: `school_code`, `driver_id`, `device_id`.

Response: generic success/message.

## Health

### `GET /v1/health`

Purpose: Lightweight backend readiness check from Settings and Diagnostics.

Auth: Optional. If a token exists, the app may attach it.

Response: `success`, `message`, `server_time`, `api_version`, `environment`, `status`, `config`, `rate_limit`.

Scalability notes: Return compact config values only. Avoid database-heavy checks.

## Bus Config

### `GET /v1/driver/bus-config?bus_id=BUS001`

Purpose: Load assigned bus details and server-controlled tracking config.

Auth: Required.

Response: `success`, `message`, `bus_config`.

### `POST /v1/driver/bus-config/update`

Purpose: Save editable bus details and tracking settings.

Auth: Required.

Request: bus identity, helper/emergency details, trip enable flags, tracking config.

Response: `success`, `message`, `bus_config`.

## Trip

### `POST /v1/trip/start`

Purpose: Start a real server-confirmed trip.

Auth: Required.

Request: `school_code`, `bus_id`, `route_id`, `driver_id`, `trip_type`, start location, `started_at`, `device_id`.

Response: `success`, `message`, non-empty `trip_id`, optional `tracking_config`.

Error behavior: Missing `trip_id` is treated as failure.

### `POST /v1/trip/pause`

Purpose: Pause active trip and stop server broadcasting.

Auth: Required.

Request: identity fields, `trip_id`, `paused_at`, optional location.

### `POST /v1/trip/resume`

Purpose: Resume paused trip with same `trip_id`.

Auth: Required.

Request: identity fields, `trip_id`, `resumed_at`, optional location.

### `POST /v1/trip/stop`

Purpose: Stop trip after server confirmation.

Auth: Required.

Request: identity fields, `trip_id`, end location, `stopped_at`, optional distance.

## Location

### `POST /v1/bus/location/update`

Purpose: Compact real-time location update for active RUNNING trip.

Auth: Required.

Request: school, bus, route, driver, real `trip_id`, compact location fields, `sequence_no`, battery/network/status.

Scalability notes: Backend should upsert latest location and append history asynchronously where possible.

### `POST /v1/bus/location/batch-update`

Purpose: Sync queued offline locations in compact batches.

Auth: Required.

Request: one `trip_id` per batch and up to 50 compact updates.

Response: `success`, `message`, `accepted_sequence_numbers`, `rejected_sequence_numbers`, `server_time`.

Scalability notes: Deduplicate using unique `trip_id + sequence_no`. Never require parent fan-out from this endpoint.

## Safety

### `POST /v1/bus/emergency`

Purpose: Send high-priority safety alerts such as breakdown, accident, medical issue, or route blocked.

Auth: Required.

Request: school, bus, route, driver, optional trip, optional location, `emergency_type`, `priority`, `message`, `created_at`, `source`.

Response: `success`, `message`, `event_id`, `server_time`, `status`.

Offline behavior: Driver App stores the event in `safety_events` and syncs later with WorkManager.

Retry behavior: Critical events are retried before normal priority events. HTTP 429 stops current sync and lets WorkManager retry later.

Scalability notes: Backend should process emergency alerts with higher priority than operational status updates and notify only relevant school/route/bus subscribers.

### `POST /v1/bus/status/update`

Purpose: Send operational status updates such as traffic delay, police check, weather delay, route blocked, or other notes.

Auth: Required.

Request: school, bus, route, driver, optional trip, `status_type`, `priority`, `message`, optional location, `sent_at`, `source`.

Response: `success`, `message`, `event_id`, `server_time`, `status`.

Offline behavior: Queued separately from location updates in `safety_events`.

Retry behavior: Retried with safety sync limits and WorkManager backoff.

## Driver Messages

### `GET /v1/driver/messages/latest`

Purpose: Fetch the latest low-frequency admin/driver message and optional admin control.

Auth: Required.

Query: `school_code`, `driver_id`, `bus_id`.

Response: `success`, `message`, `driver_message`.

Admin control types:

- `force_logout`
- `disable_broadcasting`
- `update_tracking_config`
- `mark_bus_inactive`
- `show_message`

Polling behavior: Driver App fetches on dashboard and then at low frequency. This is not chat and not WebSocket.

Rate limit behavior: HTTP 429 is shown as rate-limited and should not be retried aggressively.
