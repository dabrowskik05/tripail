# Tripail

Android app for travellers that covers the world map in paper-like fog and
permanently clears it where you have actually been. Built with Kotlin,
Jetpack Compose, Clean Architecture, Room, MapLibre, JTS, Uber H3, OpenFreeMap and Photon.

---

## Download / Demo

APK available in the [releases section](https://github.com/dabrowskik05/tripail/releases/latest).

Requires Android 8.0+ (`armeabi-v7a` / `arm64-v8a`). No account, no API keys,
nothing leaves the phone.

---

## What it does

- The map starts covered in fog. It clears where you have been — fully where you
  walked or drove, lightly in the wider surroundings.
- **Explore** button: *Just here* reveals the place you are standing in, once;
  *Whole trip* keeps revealing in the background until you end it (it switches
  itself off after 7 days by default).
- Towns open up on their own after a short stop in their centre — a drive past on
  the bypass does not count.
- The map works like a lift: World → Continent → Country → Region. Pinch to go up
  a floor, spread to go down. The app opens on the country you are in.
- Counters (towns, regions, % of areas), a passport with a stamp per country,
  past trips imported from photos or a Google Timeline export, night mode with
  lanterns, notes on towns, and "My story" — your map replayed month by month.
- Search any city, region or country (Photon) and reveal or cover it by hand.

---

## How it works

- **Trail:** GPS fixes become breadcrumbs (~150 m apart, with travel mode guessed
  from speed). Buffers around them, merged with JTS, become the three fog states
  (dense / light / clear) with a ragged inked edge.
- **Rendering:** one MapLibre style; the fog is three GeoJSON sources drawn between
  the basemap and its labels, so streets vanish and place names stay readable.
- **Stats:** "areas" are H3 cells (res 5, regions res 6) touched by the trail — the
  index is only used for counting, never shown.
- **Tracking:** a trip is a `location` foreground service started from the screen,
  so it keeps "while in use" access without background-location permission.
- **Backup:** the database and settings are included in Android's own backup and
  device transfer.
- **Offline:** everything you discovered lives in Room; without internet the map
  says so in one calm line and reloads once the network is back.

---

## Architecture

Clean Architecture + MVI, five Gradle modules:

```
:app      composition root — Application, MainActivity, Hilt, tracking service
:ui       Compose screens, ViewModels, MVI contracts, MapLibre surface
:domain   pure Kotlin — models, use cases, fog composer (JTS), repository interfaces
:data     Room, DAOs, repository impls, H3 wrapper, LocationTracker, Retrofit, PMTiles
:core     shared utilities, dispatcher qualifiers
```

`:ui` and `:data` depend on `:domain` and never on each other; `:core` depends on
no other module. Each screen is a ViewModel with immutable `State`, `Intent`s and
one-shot `Effect`s.

### Stack

| Concern | Choice |
|---|---|
| Language | Kotlin, JDK 17 |
| UI | Jetpack Compose + Material 3 |
| DI | Hilt |
| Async | Coroutines + Flow |
| Persistence | Room + DataStore |
| Maps | MapLibre GL Android |
| Geometry | JTS |
| Statistics index | Uber H3 |
| Networking | Retrofit + kotlinx.serialization |
| Map tiles | OpenFreeMap (no API key) |
| Geocoding | Photon (Room-backed cache, no API key) |
| Boundaries | Local PMTiles bundle (Natural Earth) |

---

## Build

```bash
git clone https://github.com/dabrowskik05/tripail.git
cd tripail

# local.properties
#   sdk.dir=/path/to/Android/Sdk

./gradlew assembleDebug
./gradlew test
./gradlew ktlintCheck detekt
```

JDK 17 required. No keys or secrets are needed.

Plans and status (Polish): [`docs/PLAN.md`](docs/PLAN.md), [`docs/STAN.md`](docs/STAN.md).
Product rules: [`docs/TRIPAIL_VISION.md`](docs/TRIPAIL_VISION.md).

---

## Attribution

Map tiles: [OpenFreeMap](https://openfreemap.org) © [OpenMapTiles](https://www.openmaptiles.org) via [MapLibre](https://maplibre.org).
Geocoding: [Photon](https://photon.komoot.io) · Data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright).
Boundaries: [Natural Earth](https://www.naturalearthdata.com).
Places nearby: [Wikipedia](https://www.wikipedia.org).
Statistics index: [Uber H3](https://h3geo.org).

## License

MIT — see [LICENSE](LICENSE).
