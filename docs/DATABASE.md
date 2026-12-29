# База данных (Room)

Локальное хранилище: справочник видов, traits для ручного фильтра, журнал наблюдений, снимки погоды. Файл SQLite: **`wingmark.db`** (`WingmarkDatabase.DB_NAME`).

**Версия схемы:** **2** (auto-migration 1→2 для пересборки FTS). Экспорт схемы: `core/database/schemas/`.

## ER-диаграмма

```mermaid
erDiagram
  species ||--o{ species_traits : has
  species ||--o{ sightings : observed
  sightings ||--o| weather_snapshots : optional
  species ||--o{ species_fts : fts

  species {
    string id PK
    string scientific_name
    string common_name_ru
    string ebird_code UK
    string family_ru
    string order_name
    int breeding_status
    text description_short
    string thumbnail_asset
  }

  species_traits {
    string species_id FK
    string trait_key
    string trait_value
  }

  sightings {
    string id PK
    string species_id FK
    long observed_at_epoch
    double latitude
    double longitude
    string place_label
    string note
    string audio_file_path
    float id_confidence
    string id_source
    string sync_status
  }

  weather_snapshots {
    string sighting_id PK_FK
    float temp_c
    int cloud_cover_pct
    float wind_ms
    string raw_json
  }
```

## Таблицы

### `species`

Справочник ~800 видов РФ после импорта каталога.

| Колонка | Описание |
|---------|----------|
| `id` | Стабильный PK. Для видов из 1.0 сохранён прежний идентификатор, чтобы встречи не потеряли вид |
| `common_name_ru`, `scientific_name` | Поиск и UI |
| `ebird_code` | UNIQUE. Сейчас совпадает с `id`; колонка схемы Room 2, не внешний каталог eBird |
| `breeding_status` | Enum `BreedingStatus` в `:core:model` |
| `thumbnail_asset` | Asset path или файл в `filesDir/catalog/images/` |

Индексы: `common_name_ru`, `scientific_name`, unique `ebird_code`.

### `species_fts`

FTS4 (`unicode61`), content-sync с `species` — полнотекстовый поиск по рус/лат именам в UI «Определить».

### `species_traits`

Составной PK `(species_id, trait_key, trait_value)` — несколько значений на ключ (multi-color, multi-habitat). Индекс `(trait_key, trait_value)`.

Ключи — [MANUAL_IDENTIFICATION.md](./MANUAL_IDENTIFICATION.md) / `SpeciesTraitKeys`.

### `sightings`

Пользовательские наблюдения. FK на `species` — `RESTRICT` при удалении вида из справочника.

| Поле | Заметка |
|------|---------|
| `id_source` | `IdSource`: sound / manual |
| `sync_status` | В v1.0 константа local |
| `audio_file_path` | Относительный путь в app storage, не BLOB |

### `weather_snapshots`

1:1 с sighting, CASCADE delete. Заполняется worker асинхронно.

## Типовые запросы

**Life list** (виды с хотя бы одним sighting, сортировка по последней встрече):

```sql
SELECT s.*,
       COUNT(sg.id) AS sighting_count,
       MAX(sg.observed_at_epoch) AS last_seen
FROM species s
INNER JOIN sightings sg ON sg.species_id = s.id
GROUP BY s.id
ORDER BY last_seen DESC;
```

**Sightings одного вида:**

```sql
SELECT * FROM sightings
WHERE species_id = :id
ORDER BY observed_at_epoch DESC;
```

**Ручной фильтр:** пересечение множеств trait values в памяти (`SpeciesFilterEngine`) или JOIN по выбранным ключам; счётчик «осталось N видов» — размер отфильтрованного списка.

## Импорт каталога

1. **Assets** — stub или полный JSON при первом запуске (`CatalogImporter`).
2. **ZIP pack** — распаковка → upsert `species`, `species_traits`, пути к изображениям.
3. Версия каталога в DataStore; bump справочника **не удаляет** sightings.

Медиа наблюдений: `files/audio/{sightingId}.*` — только пути в БД.

## Миграции

- При изменении schema увеличивать `version`, добавлять `Migration` или `@AutoMigration` с тестом в `core/database/src/test/`.
- Документировать bump здесь и в CHANGELOG при релизе.

## Бэкап

В пользовательский ZIP каталог **не** входит — только sightings (+ optional audio). Mapping — [OFFLINE_AND_SYNC.md](./OFFLINE_AND_SYNC.md).
