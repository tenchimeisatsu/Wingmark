# Структура проекта

Фактическая раскладка репозитория и пакетов. Gradle-модули `:feature:*` **не используются** — UI и domain живут в `:app`.

## Gradle-модули

```text
Wingmark/
├── app/                 # Compose UI, навигация, use cases, репозитории, DI, WorkManager
├── core/
│   ├── model/           # Domain-модели без Android
│   ├── database/        # Room, DAO, entities, миграции
│   ├── audio/           # Запись аудио для Sound ID
│   ├── birdnet/         # HTTP Sound ID + label → speciesId (не on-device ML)
│   ├── map/             # OpenStreetMap + offline fallback
│   ├── backup/          # Export/import .wingmark.zip
│   └── weather/         # Open-Meteo client
├── tools/
│   └── catalog-builder/ # Python: Wikipedia/Wikidata → JSON в assets
├── docs/
├── gradle/              # Version catalog (libs.versions.toml)
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

| Модуль | Пакет (корень) |
|--------|----------------|
| `:app` | `com.wingmark.app` |
| `:core:model` | `com.wingmark.core.model` |
| `:core:database` | `com.wingmark.core.database` |
| `:core:audio` | `com.wingmark.core.audio` |
| `:core:birdnet` | `com.wingmark.core.birdnet` |
| `:core:map` | `com.wingmark.core.map` |
| `:core:backup` | `com.wingmark.core.backup` |
| `:core:weather` | `com.wingmark.core.weather` |

**Сборка:** minSdk **26**, compileSdk **35**, JVM **17** — см. `app/build.gradle.kts` и catalog.

## Модуль `:app` (основной код)

```text
app/src/main/kotlin/com/wingmark/app/
├── WingmarkApplication.kt
├── MainActivity.kt
├── navigation/
│   ├── WingmarkNavHost.kt      # Bottom bar + NavHost
│   └── Routes.kt               # Строковые маршруты
├── di/                         # Hilt-модули
├── ui/
│   ├── AppRoot.kt              # First-run vs основной UI
│   ├── identify/               # Поиск, Sound ID, manual wizard
│   ├── library/                # Life list, вид, наблюдение
│   ├── more/                   # Справочник, настройки, бэкап, about
│   ├── onboarding/             # First-run wizard
│   ├── sighting/               # SaveSightingSheet
│   ├── components/             # EmptyState, OfflineBanner, SpeciesRow, …
│   └── theme/                  # Color, Theme, Type
├── domain/
│   ├── usecase/
│   ├── repository/             # Интерфейсы
│   └── manual/                 # SpeciesFilterEngine, traits
├── data/
│   ├── repository/             # Реализации Room
│   └── AppPreferences.kt       # DataStore
├── catalog/                    # Import stub/pack, downloader
├── backup/                     # Связка UI ↔ :core:backup
├── work/                       # WeatherBackfillWorker
└── location/, network/, birdnet/, weather/
```

Эталон паттерна экрана: `ui/library/SightingDetailScreen.kt` + `SightingDetailViewModel.kt`.

## Assets и каталог

```text
app/src/main/assets/catalog/
├── species_ru_v1.json    # Stub или полный список (из catalog-builder)
└── traits_ru_v1.json
```

Полный пакет с изображениями загружается в runtime → `filesDir/catalog/` (см. [OFFLINE_AND_SYNC.md](./OFFLINE_AND_SYNC.md)).

## Тесты

| Путь | Назначение |
|------|------------|
| `core/database/src/test/` | DAO, миграции |
| `core/backup/src/test/` | Export/import ZIP |
| `core/birdnet/src/test/` | Label mapper |
| `app/src/test/` | ViewModel, domain (по мере появления) |

Команда: `./gradlew test` из корня.

## План (не реализовано)

Выделение `:feature:identify`, `:feature:library`, `:feature:settings` — возможный рефакторинг; до появления в `settings.gradle.kts` не описывать как текущую структуру.
