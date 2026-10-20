# Dev tools (Wingmark)

Сборка JSON каталога для приложения. Продуктовая документация — [docs/README.md](../docs/README.md); правила traits — [docs/MANUAL_IDENTIFICATION.md](../docs/MANUAL_IDENTIFICATION.md).

## catalog-builder

Generates `app/src/main/assets/catalog/species_ru_v1.json` and `traits_ru_v1.json` — full Russian checklist (~800 species) and manual-filter traits, compatible with `CatalogImporter`.

**Sources (dev-time, no runtime eBird API in the app):**

- [eBird taxonomy CSV](https://api.ebird.org/v2/ref/taxonomy/ebird) (species + Russian common names via `locale=ru`)
- [Wikipedia: List of birds of Russia](https://en.wikipedia.org/wiki/List_of_birds_of_Russia) (checklist + breeding status hints)
- Optional filter: eBird region species list (`EBIRD_API_TOKEN` + `--fetch-ebird-region RU`)

### Requirements

- Python 3.10+
- Network access on first run (downloads taxonomy + Wikipedia)

### Generate catalog (default)

From repository root:

```bash
python3 tools/catalog-builder/build_catalog.py
python3 tools/catalog-builder/build_traits.py
```

`build_traits.py` reads the species JSON and writes `traits_ru_v1.json` (order/family heuristics + optional overrides in `tools/catalog-builder/data/species_traits_overrides.json`). Fails if MVP coverage (`size` + `habitat` + `primary_color`) is below 70%.

Cached taxonomy files are stored under `tools/catalog-builder/data/cache_ebird_taxonomy*.csv`. To refresh taxonomy:

```bash
python3 tools/catalog-builder/build_catalog.py
# re-downloads taxonomy by default
```

Offline rebuild (after caches exist):

```bash
python3 tools/catalog-builder/build_catalog.py --skip-download
```

### Optional: intersect with official eBird RU spplist

Requires a free [eBird API token](https://ebird.org/api/keygen):

```bash
export EBIRD_API_TOKEN='your-token'
python3 tools/catalog-builder/build_catalog.py --fetch-ebird-region RU
```

### Optional: build from a code list

```bash
python3 tools/catalog-builder/build_catalog.py \
  --source ebird-codes \
  --codes-file tools/catalog-builder/data/ru_species_codes.example.txt
```

### Output validation

The script checks JSON shape (`format_version`, `species_count`, required species fields, unique `id`/`ebird_code`) before writing.

After updating assets, verify the Android build:

```bash
./gradlew :app:assembleDebug
```
