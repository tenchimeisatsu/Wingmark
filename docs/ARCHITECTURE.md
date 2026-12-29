# Архитектура

Клиентское **Android-only** приложение без облака пользовательских данных в v1.0. Справочник и журнал на устройстве; сеть нужна для определения по пению, тайлов OpenStreetMap и backfill погоды.

Подробнее о модулях и папках — [PROJECT_STRUCTURE.md](./PROJECT_STRUCTURE.md).

## Слои

```mermaid
flowchart TB
  subgraph ui [Presentation — :app]
    NAV[NavHost + BottomBar]
    VM[ViewModels + UiState]
  end

  subgraph domain [Domain — :app]
    UC[Use cases]
    FE[SpeciesFilterEngine]
  end

  subgraph data [Data]
    REPO[Repositories]
    ROOM[(Room :core:database)]
    FS[filesDir]
    NET[OkHttp clients]
  end

  NAV --> VM
  VM --> UC
  VM --> FE
  UC --> REPO
  FE --> REPO
  REPO --> ROOM
  REPO --> FS
  UC --> NET
```

| Слой | Ответственность |
|------|-----------------|
| **Presentation** | Compose-экраны, `StateFlow`, навигация |
| **Domain** | Use cases, ручной фильтр, контракты репозиториев |
| **Data** | Room, импорт каталога, HTTP (определение по пению, погода), карта OSM |

**Паттерны:** MVVM + unidirectional flow; Hilt для DI; Coroutines + Flow.

## Зависимости между Gradle-модулями

`:app` → все `:core:*`. `:core:database` → `:core:model`. Остальные core-модули не зависят от `:app`.

## Ключевые потоки

### Sound ID (online)

1. `:core:audio` — запись PCM/WAV на устройстве (≈3–30 с).
2. При Stop: проверка сети → `:core:birdnet` `POST` analyze → список predictions.
3. `SpeciesLabelMapper` сопоставляет label с `species.id` в Room; опционально post-filter по чеклисту РФ.
4. UI — `SoundResultsScreen`; сохранение — `SaveSightingSheet` + локальный путь к аудио.

Без сети — ошибка/диалог и CTA в ручной wizard или поиск по имени.

### Ручной определитель (offline после каталога)

- `SpeciesFilterEngine` + индекс traits из Room.
- Шаги UI — `ManualWizardSteps` / `SpeciesTraitKeys` ([MANUAL_IDENTIFICATION.md](./MANUAL_IDENTIFICATION.md)).
- Из Sound ID можно передать pre-filter по top кандидатам.

### Журнал

- CRUD sightings через use cases → `SightingRepository` → Room.
- Life list — агрегирующий запрос (count, last seen) — см. [DATABASE.md](./DATABASE.md).

### Каталог

- Первый запуск: import из assets (stub) или полный ZIP ([OFFLINE_AND_SYNC.md](./OFFLINE_AND_SYNC.md)).
- `CatalogPackRepository` + workers для обновления при сети.

### Карта

- `:core:map` — тайлы OpenStreetMap при сети; без сети остаются координаты.

### Погода

- После сохранения наблюдения — `WeatherBackfillWorker` → `:core:weather` → Open-Meteo → `weather_snapshots`.
- Не блокирует save; без сети поле пустое.

### Бэкап

- `:core:backup` — ZIP manifest + sightings + life_list + optional audio.
- `:app` — SAF UI, applier в Room.

## Технологии

| Категория | Выбор |
|-----------|--------|
| UI | Jetpack Compose, Material 3 |
| Navigation | Navigation Compose |
| DI | Hilt |
| DB | Room 2.x, FTS4 для species |
| Prefs | DataStore |
| Network | OkHttp, kotlinx.serialization |
| Background | WorkManager |
| Maps | osmdroid, OpenStreetMap |
| Tests | JUnit 4, Turbine (Flow), Room testing |

Версии — `gradle/libs.versions.toml`.

## Ошибки и деградация

| Ситуация | Поведение |
|----------|-----------|
| Нет сети | Sound ID недоступен; баннер; журнал и ручной поиск работают |
| Каталог не полный | Placeholder карточек; CTA «Справочник» в «Ещё» |
| Нет RECORD_AUDIO | Объяснение + settings |
| API timeout / 5xx | Retry + ручной поиск |
| Нет сети для карты | Остаются координаты; остальное работает |

## Безопасность

- `sdk.dir` и ключ выпуска — только `local.properties` / секреты CI (не в git).
- Base URL определения по пению — `BuildConfig` / `gradle.properties` без секретов пользователя.
- Аудио для анализа уходит на WildEcho; см. [INTEGRATIONS.md](./INTEGRATIONS.md) и [PRIVACY.md](../PRIVACY.md).

## Расширяемость

- Domain-модели и формат бэкапа — platform-agnostic (задел под iOS v2.0 в [ROADMAP.md](./ROADMAP.md)).
- `MapProvider` в `:core:map` позволяет сменить провайдера без переписывания UI.
