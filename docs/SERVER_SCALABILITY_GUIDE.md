# Server Scalability Guide

This guide defines the expected backend architecture for the Driver App through Phase 8.

## Driver App Responsibility

1. Send one compact update per bus per interval.
2. Use throttling by time, distance, accuracy, and tracking mode.
3. Queue only throttling-approved updates when offline.
4. Use batch sync for pending locations.
5. Never send updates directly to parents.
6. Never send full route history repeatedly.

## Backend Responsibility

1. Accept driver location updates.
2. Validate auth, bus, driver, and trip.
3. Deduplicate using `trip_id + sequence_no`.
4. Store latest location in a lightweight latest-location table/cache.
5. Store history asynchronously or in an append-only table.
6. Parent live view must read latest location cache, not heavy history queries.
7. Use WebSocket, SSE, MQTT, or route-level subscriptions for 10,000 parents.
8. Use an HTTP cached latest-location endpoint as fallback.
9. Use rate limits and server-driven throttling.
10. Avoid per-parent SQL polling every second.

## 2GB RAM Strategy

1. Keep latest location data small.
2. 100 buses means latest-location cache has only around 100 active records.
3. At a 5-second driver interval, backend receives about 20 updates/sec.
4. At a 10-second driver interval, backend receives about 10 updates/sec.
5. Parent traffic must be served from cache or push channels.
6. Parent apps should subscribe by `bus_id` or `route_id`.
7. Avoid storing all active WebSocket state in heavy objects.
8. Compress responses where useful.
9. Use connection pooling.
10. Avoid N+1 queries.

## Recommended Backend Tables

- `drivers`
- `buses`
- `routes`
- `trips`
- `latest_bus_locations`
- `bus_location_history`
- `driver_devices`
- `sync_logs`

## `latest_bus_locations`

Recommended columns:

- `bus_id` primary key
- `trip_id`
- `route_id`
- `latitude`
- `longitude`
- `accuracy`
- `speed`
- `bearing`
- `status`
- `sequence_no`
- `recorded_at`
- `updated_at`

## Deduplication

Use a unique index:

```text
trip_id + sequence_no
```

The backend should ignore duplicate sequence numbers for the same trip.

## Parent Live Endpoint Recommendation

HTTP fallback:

```text
GET /v1/parent/bus/latest-location?bus_id=BUS001
```

Push options:

- WebSocket topic: `school/{school_code}/route/{route_id}`
- SSE stream by route
- MQTT topic by bus/route if backend supports it

Do not implement Parent App in this Android project.

## Safety And Admin Message Notes

1. Emergency/status events are low frequency compared with location updates.
2. Store emergency events separately from location history.
3. Do not push emergency events to all parents globally.
4. Notify only relevant school, route, or bus subscribers.
5. Admin messages should be cached and fetched at low frequency.
6. Driver message polling should not exceed 60 seconds during active trip.
7. Use a priority queue or indexed table for emergency events.
8. Emergency alerts must still require authentication.
9. Emergency processing should not block latest-location updates.
10. Admin tracking overrides must be validated before use.
