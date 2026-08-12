# SolarFlare: Space Weather & Aurora Tracker
### Architecture & Build Plan

## 1. Product Summary

SolarFlare turns raw space-weather telemetry (solar wind speed, sunspot number,
Kp index / geomagnetic storm level) into plain-language alerts, and layers a
crowdsourced aurora-sighting heat map on top. Two core loops:

1. **Push loop**: background worker polls NOAA SWPC → if Kp ≥ user threshold
   AND user's latitude band is in the auroral oval for that Kp → FCM/local
   notification.
2. **Social loop**: users geotag and upload a sighting photo → appears on a
   live map for everyone nearby.

## 2. Tech Stack

| Layer | Choice | Why |
|---|---|---|
| Language | Kotlin | standard, coroutines/Flow fit polling + streams well |
| UI | Jetpack Compose + Material 3 | fastest to build dashboard + map screens |
| Async | Coroutines + Flow | clean for periodic network + DB streams |
| Networking | Retrofit + OkHttp + kotlinx.serialization | NOAA SWPC returns JSON |
| Local DB | Room | cache last-known space weather + offline sightings queue |
| Background work | WorkManager (periodic + expedited) | survives reboots/doze, battery-friendly polling |
| Location | FusedLocationProviderClient (coarse) | only need lat band, not precise GPS |
| Push | Firebase Cloud Messaging | server-triggered alerts (e.g. "CME just erupted") in addition to on-device polling |
| Maps | Google Maps Compose + Maps SDK | heat map + sighting pins |
| Photo storage | Firebase Storage + Firestore (metadata: lat/lng, timestamp, url, kp-at-time) | simplest managed backend for a solo/small team build |
| DI | Manual DI via a small `AppContainer` (swap for Hilt later if team grows) | keeps starter project dependency-light |

## 3. Data Sources (NOAA SWPC — all free, no key required)

- **Kp index (planetary, 3-hr + 1-min forecast):**
  `https://services.swpc.noaa.gov/products/noaa-planetary-k-index.json`
- **27-day outlook (solar wind speed, flux, Kp):**
  `https://services.swpc.noaa.gov/text/27-day-outlook.txt`
- **Solar wind plasma (real-time, ACE/DSCOVR):**
  `https://services.swpc.noaa.gov/products/solar-wind/plasma-7-day.json`
- **Solar wind magnetic field (Bz — critical for aurora likelihood):**
  `https://services.swpc.noaa.gov/products/solar-wind/mag-7-day.json`
- **Sunspot number:**
  `https://services.swpc.noaa.gov/json/sunspot_report.json`
- **Geomagnetic storm alerts/watches (human-readable + structured):**
  `https://services.swpc.noaa.gov/products/alerts.json`
- **Aurora forecast/OVATION model (viewline probability grid):**
  `https://services.swpc.noaa.gov/json/ovation_aurora_latest.json`

All of these are polled server-side too (see §6) so the client never has to
hit NOAA directly if you want tighter control/caching — but the starter
project queries them directly from the client for simplicity.

## 4. Translating Kp → "will I see it" plain language

Rough auroral-oval latitude bands (geomagnetic latitude, not geographic —
starter project treats them as approx. equal, which is fine for an MVP):

| Kp | Visible down to (mag. lat) | Plain language |
|---|---|---|
| 0–2 | ~65-70° (Arctic Circle) | "Aurora active near the poles only" |
| 3 | ~62° | "Quiet — far-north skywatchers only" |
| 4 | ~58° | "Minor storm — northern Scandinavia, Alaska, N. Canada" |
| 5 | ~55° | "Moderate storm — UK, southern Canada, N. US states possible" |
| 6 | ~50° | "Strong storm — much of northern US/Europe" |
| 7 | ~45° | "Severe storm — mid-latitudes, e.g. NY, Chicago, Berlin" |
| 8–9 | ~40° and below | "Extreme storm — visible unusually far south" |

The alert worker compares the user's stored latitude band against this table
whenever a fresh Kp reading arrives.

## 5. Android-Specific Hooks — how they're implemented

### Background location alerts
- `WorkManager` periodic worker (`KpAlertWorker`, ~15-30 min interval — the
  WorkManager minimum) fetches latest Kp from NOAA.
- Uses `FusedLocationProviderClient.getCurrentLocation` with
  `PRIORITY_BALANCED_POWER_ACCURACY` (coarse) — only need lat, not a precise
  fix, to minimize battery/privacy footprint.
- Requires `ACCESS_COARSE_LOCATION`; for Android 10+ background location,
  requires the separate `ACCESS_BACKGROUND_LOCATION` permission with its own
  rationale screen (Play Store policy requires justifying this explicitly).
- Compares Kp to the visibility table above; if the user's stored lat band
  qualifies, fires a local notification, and (optionally) the same event is
  pushed server-side via FCM to catch users whose worker hasn't run yet.
- **Alternative for production**: move the polling server-side (a small
  Cloud Function on a schedule) and use FCM topic subscriptions per latitude
  band (e.g. `kp5_band_55N`) — much better battery life than every device
  polling NOAA independently. The starter ships the client-side version
  because it needs no backend to run, but §6 shows the topic design so you
  can migrate later without an app rewrite.

### Community sightings feed
- Upload flow: camera/gallery picker → compress → upload to Firebase Storage
  → write a Firestore doc with `{lat, lng, timestamp, imageUrl, kpAtCapture}`.
- Map screen: Firestore snapshot listener within the visible map bounds,
  rendered as clustered markers; a heat-map overlay (Maps SDK
  `HeatmapTileProvider`) built from recent sighting coordinates.
- Offline-friendly: pending uploads are queued in Room and retried via
  WorkManager if the user is offline when they capture a sighting.

## 6. Suggested Backend (optional, for scaling past client-only polling)

Not required for MVP, but the natural next step:
- Cloud Function on a schedule (every 5-10 min) hits NOAA, computes Kp
  band crossings, and publishes to FCM topics like `kp_ge_5`, `kp_ge_7`.
- Client subscribes to whichever topic matches its stored lat band and to a
  general `alerts_all` topic for severe/extreme watches.
- This removes per-device polling entirely, which is both better battery and
  guarantees everyone gets the alert within seconds of a threshold crossing
  rather than on the next WorkManager cycle.

## 7. Suggested Screen List (MVP)

1. **Home / Dashboard** — current Kp gauge, solar wind speed, Bz, sunspot
   number, plain-language "aurora chances tonight" summary for the user's
   location.
2. **Sightings Map** — heat map + pins, tap pin → photo + timestamp.
3. **Upload Sighting** — camera/gallery → location auto-fill → post.
4. **Alerts Settings** — Kp threshold slider (default 5), quiet hours,
   notification style.
5. **Onboarding** — location permission rationale, notification permission
   (Android 13+ `POST_NOTIFICATIONS`), first Kp threshold pick.

## 8. Permissions Checklist

- `INTERNET`
- `ACCESS_COARSE_LOCATION`
- `ACCESS_BACKGROUND_LOCATION` (Android 10+, needs Play Store "Prominent
  Disclosure" flow + separate runtime request after coarse is granted)
- `POST_NOTIFICATIONS` (Android 13+)
- `CAMERA` + `READ_MEDIA_IMAGES` (photo upload)

## 9. What the starter project includes vs. stubs

**Included, working:**
- Gradle project skeleton (Kotlin DSL), module structure
- NOAA API service + repository (Kp index, solar wind, alerts)
- Room DB for caching + offline sighting queue
- WorkManager `KpAlertWorker` with the lat-band visibility table and local
  notification firing
- Compose Home dashboard wired to the repository
- Theme, navigation scaffold

**Stubbed (needs your API keys / Firebase project to finish):**
- Google Maps screen (compiles, needs a Maps API key in `local.properties`)
- Firebase Storage/Firestore upload calls (needs `google-services.json` from
  your own Firebase project)
- FCM (needs the same Firebase project; topic-subscription code included)

## 10. Next Steps After This Starter

1. Create a Firebase project → add Android app → drop `google-services.json`
   into `app/`.
2. Get a Google Maps API key → add to `local.properties` as
   `MAPS_API_KEY=...`.
3. Flesh out the Upload and Map screens against Firestore/Storage.
4. Decide MVP vs. later: client-side polling (ships today) vs. server-side
   FCM topics (better battery, needs a Cloud Function).
5. Add a Play Store background-location disclosure page before requesting
   `ACCESS_BACKGROUND_LOCATION`.
