# Phase 10 Release Checklist

- Version code/name: `1` / `1.0.0`.
- Signing: add Play/Internal keystore through local Gradle properties or CI secrets. Do not commit keystore.
- R8/ProGuard: enabled for release with Retrofit/Gson/Room/WorkManager rules.
- Release logging: verbose logging disabled by BuildConfig.
- API URL default: `https://indianservers.com/busapi/`; still editable in Settings.
- Privacy policy: must be hosted by Indian Servers/school before Play Store listing.
- Permissions declaration: location, foreground service location, notification, internet.
- Foreground service declaration: service has `foregroundServiceType="location"`.
- Play Store data safety: disclose active-trip location collection and offline local queue.
- Server endpoint readiness: validate all `v1` endpoints in `API_CONTRACT.md`.
- School onboarding: configure school code, driver credentials, bus assignment, and backend base URL.
- Driver training: explain tracking notification, stop action, emergency alerts, and logout.
- Support diagnostics: use Diagnostics screen and readiness summary; do not request passwords/tokens.
- Rollback plan: keep previous signed APK and backend-compatible API version available.
