# Внешние интеграции

Принцип v1.0: **бесплатные тарифы** или отказ от фичи с понятной деградацией. Конфигурация URL — `gradle.properties` / `BuildConfig`. Ключ карты не нужен.

## Сводная таблица

| Сервис | MVP | Платно? | Offline |
|--------|-----|---------|---------|
| OpenStreetMap / osmdroid | ✅ online | нет | ❌ tiles |
| Nominatim | ✅ online | нет | офлайн-города Wikidata CC0 |
| WildEcho | ✅ | нет | ❌ |
| Catalog pack CDN | ✅ | $0 target | ✅ after download |
| Open-Meteo | ✅ async | нет | ❌ |
| Wikipedia / Wikidata каталог | ✅ | нет | ✅ в APK |
| xeno-canto | ❌ | Free API | — |
| Firebase user data | ❌ | — | — |

---

## OpenStreetMap

| | |
|--|--|
| **Назначение** | Карта точек наблюдений |
| **Модуль** | `:core:map` |
| **Ключ** | не нужен |

Тайлы: `tile.openstreetmap.org`. Подпись: © OpenStreetMap contributors, данные ODbL. Без сети остаются координаты.

---

## Nominatim

Поиск места запускается кнопкой, не по мере набора. Есть кэш и пауза не чаще одного запроса в секунду. User-Agent содержит URL репозитория.

---

## Определение по пению (WildEcho)

| | |
|--|--|
| **Назначение** | Подсказка вида по записи с микрофона |
| **Модуль** | `:core:birdnet` (имя историческое) |
| **Режим** | **Только online** |
| **Config** | `wingmark.soundIdApiBaseUrl`; пусто = публичный WildEcho |

### Контракт клиента (MVP)

- Публичный WildEcho: `POST /v1/identify`, файл записи.
- Если задан свой `wingmark.soundIdApiBaseUrl`, клиент может использовать контракт `POST /v1/analyze`.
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

## Каталог видов

Список птиц России собирается из Wikipedia (CC BY-SA) и Wikidata (CC0). Подробности: [tools/README.md](../tools/README.md).

---

## xeno-canto (post-MVP)

Эталонные записи в карточке вида — отключено в v1.0; только user audio. При включении: CC attribution, cache policy.

---

## Геолокация

Только `LocationManager` Android. Google Play Services не используются. Sign-In — не в v1.0.
