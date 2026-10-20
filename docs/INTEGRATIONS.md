# Внешние интеграции

Принцип v1.0: **бесплатные тарифы** или отказ от фичи с понятной деградацией. Конфигурация URL — `gradle.properties` / `BuildConfig`; ключ MapKit — `local.properties`.

## Сводная таблица

| Сервис | MVP | Платно? | Offline |
|--------|-----|---------|---------|
| Yandex MapKit | ✅ online | Free tier ≤25k MAU | ❌ tiles |
| Sound ID API | ✅ | Hosting TBD | ❌ |
| Catalog pack CDN | ✅ | $0 target | ✅ after download |
| Open-Meteo | ✅ async | No | ❌ |
| eBird API (runtime) | ❌ | — | — |
| eBird taxonomy (dev) | ✅ | Free | — |
| xeno-canto | ❌ | Free API | — |
| Firebase user data | ❌ | — | — |

---

## Yandex MapKit

| | |
|--|--|
| **Назначение** | Карта точек наблюдений |
| **Модуль** | `:core:map` |
| **Ключ** | `yandex.mapkit.api.key` в `local.properties` |

Free tier: [MapKit](https://yandex.com/maps-api/products/mapkit) до 25 000 MAU; копирайт Яндекса и ссылка на [условия API](https://yandex.ru/legal/maps_api/) в «О приложении».

**Ограничения:**

- Не кэшировать данные геокодера в БД для повторного использования — в MVP храним **координаты** + optional **ручной** `place_label`.
- Offline cache тайлов MapKit — **платная** опция → fallback: список координат, deep link `yandexmaps://` / web.

**Альтернатива:** MapLibre + OSM через абстракцию `MapProvider` — запасной план, не реализован.

---

## Sound ID (HTTP, BirdNET-совместимый)

| | |
|--|--|
| **Назначение** | ID по записи с микрофона |
| **Модуль** | `:core:birdnet` (имя историческое) |
| **Режим** | **Только online** — on-device ML не в v1.0 |
| **Config** | `wingmark.soundIdApiBaseUrl` |

Ориентир бэкенда: [BirdNET-Analyzer](https://github.com/kahst/BirdNET-Analyzer) или эквивалент; хостинг — отдельное решение (self-host / free tier).

### Контракт клиента (MVP)

- `POST /v1/analyze` (или аналог): multipart audio (wav/flac, 3–30 s), optional `lat`, `lng`, `week_of_year`.
- Response: `{ predictions: [{ label, scientific_name, confidence }] }`.
- Ошибки: нет сети, timeout, 503, payload too large → retry + ручной поиск.

### Приватность

- Клип только для анализа; не смешивать с «облаком» пользователя.
- Целевое retention на сервере: **не хранить** аудио после ответа.
- Пояснение в UI перед первым использованием.

### Клиент

- Запись — `:core:audio`; upload после Stop при наличии сети.
- `SpeciesLabelMapper` → `species.id` в Room; post-filter по чеклисту RU рекомендован.

**Debug:** без base URL — fake client для UI.

---

## Open-Meteo

| | |
|--|--|
| **Модуль** | `:core:weather` |
| **Auth** | Нет |
| **Use** | Archive/current для `lat/lng` + `observedAt` |

Пример archive API: `https://archive-api.open-meteo.com/v1/archive?...&hourly=temperature_2m,cloud_cover,wind_speed_10m`

Backfill через WorkManager; не блокирует save sighting.

---

## eBird

| | |
|--|--|
| **Runtime в приложении** | **Нет** — только локальный каталог |
| **Dev** | `tools/catalog-builder` — taxonomy CSV, optional region RU |

Terms: [eBird API Terms](https://ebird.org/api/v2/) — review перед публикацией в Store.

---

## xeno-canto (post-MVP)

Эталонные записи в карточке вида — отключено в v1.0; только user audio. При включении: CC attribution, cache policy.

---

## Google Play Services

Fused location — preferred; fallback `LocationManager` без GMS. Sign-In — не в v1.0.
