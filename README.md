# SolarFlare

Space weather & aurora tracker starter project. See `ARCHITECTURE.md` for the
full design writeup (data sources, Kp→visibility model, background-alert
design, sightings-feed design).

## What's working out of the box

- Open in Android Studio (Koala+ recommended), let Gradle sync.
- Run on a device/emulator with **API 26+**.
- The Home screen will pull live Kp index, solar wind speed, and Bz from
  NOAA's public SWPC API — no key needed — and show a plain-language aurora
  summary.
- A WorkManager job polls every 30 min and fires a local notification if Kp
  crosses 5 and your coarse location's latitude qualifies (see
  `ARCHITECTURE.md` §4 for the visibility table).

## What needs your own keys before it fully works

1. **Google Maps** (Sightings map screen):
   - Copy `local.properties.example` → `local.properties`.
   - Add `sdk.dir` (your Android SDK path) and `MAPS_API_KEY`.
2. **Firebase** (push notifications via FCM, photo upload via
   Storage/Firestore):
   - Create a Firebase project, add an Android app with package
     `com.solarflare.app`.
   - Download `google-services.json` into `app/`.
   - Uncomment the `com.google.gms.google-services` plugin lines in both
     `build.gradle.kts` files.

## Project layout

```
app/src/main/java/com/solarflare/app/
  data/
    model/        # NOAA response + domain models
    network/       # Retrofit service + client setup
    repository/    # Kp -> plain language translation lives here
    db/            # Room: offline sighting queue / cache
  work/            # WorkManager background Kp-alert job
  notification/    # Local notifications + FCM service stub
  ui/
    home/          # Dashboard
    map/           # Sightings map (Google Maps Compose)
    upload/        # Report-a-sighting flow (stub)
    theme/
  MainActivity.kt
  SolarFlareApp.kt
```

## Next steps

See `ARCHITECTURE.md` §10 for a prioritized punch list (Maps key → Firebase
project → finish Upload/Map screens → decide on client vs. server-side
polling for alerts).
