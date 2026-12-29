<p align="center">
  <img
    src="assets/wingmark-readme-banner.png"
    alt="Wingmark"
    width="920"
    style="max-width:100%;height:auto;border-radius:16px;"
  />
</p>

Russian version: [README.md](./README.md)

Wingmark is an Android app for birdwatching in Russia. You can identify a bird by song or field marks, open the handbook, and save a sighting to the journal.

Data stays on the phone. There is no account and no cloud. You can save a copy of the journal as a `.wingmark.zip` file.

The project is free, with no ads and no subscriptions. Source code is available under the [GNU GPL v3](./LICENSE). Third-party libraries and data are listed in [NOTICE](./NOTICE).

## Four tabs

| Tab | Contents |
|-----|----------|
| **Identify** | Song recording, identification by field marks, and recent sightings |
| **Handbook** | Search by Russian name, scientific name, or family, plus the species page |
| **Journal** | Sightings by date and the list of species you have recorded |
| **More** | Handbook photos, settings, journal backup, and app information |

### Identify

- **By song.** Record a few seconds and the app suggests candidate species. Network is required. Check the result against photos.
- **By field marks.** Size, place, colour, bill, and later steps narrow the list. This works offline.
- After you choose a species, you can save a sighting: date, time, place, and a note.

### Handbook

The species list is already in the app. Search matches the Russian name, scientific name, and family. The species page shows photos, a short note, and your sightings of that bird.

Photos of about 800 species can be downloaded in **More**, preferably over Wi‑Fi. After download they are available offline.

### Journal

The journal opens on the sighting feed. Next to it is **Recorded species**. A sighting has a card with the species photo, place, and note. The map of points works online; offline, coordinates remain.

### More

- **Handbook photos** — download or remove images
- **Settings** — colour scheme, light or dark theme
- **Save a copy** and **Restore journal**
- **About** — version and sources

On first launch a short wizard explains what works offline, offers to download photos, and asks for microphone and location access.

## Network

| Offline | Needs network |
|---------|----------------|
| handbook, search, and identification by field marks | identification by song |
| journal and sighting edits | OpenStreetMap map |
| saved species photos | fresh photos, notes, and weather for older points |

Without a network, song recording does not start. You can still identify a species by field marks or find it in the handbook.

## Not in this version

- identification from a photo
- recognition entirely on the phone
- accounts and sync between devices
- third-party reference recordings in the handbook

Plans for later versions: [docs/ROADMAP.md](./docs/ROADMAP.md).

## For developers

Kotlin, Jetpack Compose, Hilt, Room. Android API 26+.

### Requirements

| | |
|---|---|
| Android Studio | [Ladybug+](https://developer.android.com/studio) |
| JDK | 17+ |
| SDK | compileSdk 35 |

Full catalog tooling: Python 3.10+ → [tools/README.md](./tools/README.md).

### Quick start

```bash
git clone https://github.com/tenchimeisatsu/Wingmark.git
cd Wingmark
cp local.properties.template local.properties
# set sdk.dir in local.properties
./gradlew :app:assembleDebug
./gradlew test
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

| File | Purpose |
|------|---------|
| `local.properties` | `sdk.dir` path; for a release build, signing properties. Do not commit this file |
| `gradle.properties` | optional catalog and song-identification URLs → [INTEGRATIONS.md](./docs/INTEGRATIONS.md) |

If the identification service URL is unset, the public WildEcho service is used. The OpenStreetMap map does not need an API key.

Release signing is described in [CONTRIBUTING.en.md](./CONTRIBUTING.en.md). The release key is not stored in the repository.

In Android Studio: **File → Open**, then Run the **app** module. On an emulator, enable network and Location in Extended controls.

Checks before a change is accepted: GitHub Actions builds a debug APK and runs `./gradlew test`. A broken build or a failing test is not treated as ready.

### Modules

| Module | Purpose |
|--------|---------|
| `:app` | UI and navigation |
| `:core:model` | models without Android |
| `:core:database` | Room and catalog import |
| `:core:birdnet` | HTTP client for song identification |
| `:core:audio` | recording |
| `:core:map` | OpenStreetMap and offline fallback |
| `:core:backup` | save and restore `.wingmark.zip` |
| `:core:weather` | Open-Meteo weather |

Repository layout: [PROJECT_STRUCTURE.md](./docs/PROJECT_STRUCTURE.md).

How to propose a change, report a bug, and take part: [CONTRIBUTING.en.md](./CONTRIBUTING.en.md), [CODE_OF_CONDUCT.md](./CODE_OF_CONDUCT.md), [SECURITY.md](./SECURITY.md).

Privacy: [PRIVACY.en.md](./PRIVACY.en.md).

## Data sources

- Map: © OpenStreetMap contributors, data under [ODbL](https://www.openstreetmap.org/copyright).
- Weather: [Open-Meteo](https://open-meteo.com/), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- Species photos are downloaded from iNaturalist and Wikimedia Commons. Only images with an author and an open license are shown: CC0, public domain, CC BY, or CC BY-SA.
- Short notes come from Wikipedia and may be shortened. Wikipedia text is available under [CC BY-SA](https://creativecommons.org/licenses/by-sa/4.0/).
- Song identification uses the public [WildEcho](https://wildecho.arunrajiah.com/) service by default.
- The bundled catalog is built from the Wikipedia checklist of birds of Russia and Wikidata taxonomy.

Full list: [NOTICE](./NOTICE).

## License

Copyright © 2026 Artyom Kondratyev.

Wingmark is distributed under the [GNU General Public License v3.0](./LICENSE). You may use, study, modify, and share the program if derivative works stay under the same license and include the source code.

Third-party components: [NOTICE](./NOTICE).

## Documentation

| | |
|--|--|
| Index | [docs/README.md](./docs/README.md) |
| Product | [PRD](./docs/PRD.md) · [Screens](./docs/SCREENS_AND_FLOWS.md) |
| Technical | [Architecture](./docs/ARCHITECTURE.md) · [Integrations](./docs/INTEGRATIONS.md) |
| Docs guide | [DOCS_GUIDE.md](./docs/DOCS_GUIDE.md) |
| Contributing | [CONTRIBUTING.en.md](./CONTRIBUTING.en.md) |
