# Офлайн, хранение и синхронизация

Стратегия данных v1.0: **offline-first** для справочника и журнала; **online-only** для Sound ID и тайлов карты.

## Матрица данных

| Данные | Хранение | Offline | Online |
|--------|----------|---------|--------|
| Species + traits | Room | ✅ после каталога | ✅ + обновление pack |
| Иллюстрации | `filesDir/catalog/images/` | ✅ после pack | те же файлы |
| Sightings, audio | Room + `filesDir` | ✅ | ✅ |
| Sound ID | HTTP | ❌ | ✅ |
| Map tiles | OpenStreetMap | координаты | ✅ |
| Погода | `weather_snapshots` | optional empty | backfill |

Правило для пользователя: в поле без SIM доступны журнал, wizard и справочник **если пакет уже скачан**. Sound ID не блокирует офлайн-функции.

## Пакет каталога

### Состав ZIP (production)

```text
manifest.json           # catalog_version, counts
species_ru_v1.json
traits_ru_v1.json
images/
  {species_id}.webp
```

- **Stub в APK** — урезанный набор для dev/demo.
- **Полный pack** — загрузка из «Ещё → Справочник» (Wi‑Fi recommended), проверка SHA-256, resume через downloader.

### Import

1. Распаковка в `filesDir/catalog/`.
2. Room transaction: upsert species + traits.
3. DataStore: `catalog_version`, флаг завершения загрузки.

Обновление версии перезаписывает справочные таблицы; **sightings не трогаются**.

### Оценка места

| Компонент | Ориентир |
|-----------|----------|
| APK + stub | 15–40 MB |
| Полный pack + webp | 30–120 MB |
| Аудио пользователя | ~1 MB/мин, растёт |

## Пользовательский бэкап `.wingmark.zip`

Реализация: `:core:backup` (`BackupFormat`).

```text
manifest.json       # format_version: 1, exported_at, app_version, …
sightings.json
life_list.json      # derived cache
audio/              # optional
  {sightingId}.flac
```

- MIME: `application/zip`, расширение `.wingmark.zip`.
- Каталог видов **не** включается — на новом устройстве снова скачать pack или использовать stub.

**Export:** «Ещё → Экспорт» — опция с аудио / без, preview размера, SAF `CreateDocument`.

**Import:** validate `format_version`, merge или replace по выбору; конфликт по `sighting.id` — skip или overwrite.

Рекомендация UX: периодический напоминатель о бэкапе (optional WorkManager) — не обязательно в v1.0.

## MVP: без облака и регистрации

- Данные привязаны к установке на устройстве.
- Firebase Storage и платные bucket’ы — **вне** v1.0 (см. [PRD.md](./PRD.md)).
- Sound ID — отдельный сервис анализа, не хранилище журнала ([INTEGRATIONS.md](./INTEGRATIONS.md)).

## WorkManager (best-effort)

| Worker | Сеть | Назначение |
|--------|------|------------|
| `WeatherBackfillWorker` | required | Open-Meteo для saved sighting |
| Catalog update | required | Проверка новой версии pack (manual trigger) |

Сбои — silent retry; сохранение наблюдения не ждёт worker.

## Будущее (v1.1+)

| Вариант | Sync | Стоимость |
|---------|------|-----------|
| Firebase Auth + Firestore Spark | JSON sightings **без audio** | $0 в лимитах |
| Export на Google Drive пользователя | ZIP в их 15 GB | $0, сложнее UX |

Детали версий — [ROADMAP.md](./ROADMAP.md). При появлении sync обновить этот файл и PRD, не дублировать в ARCHITECTURE.

## Uninstall

Удаление приложения без бэкапа = потеря данных — предупреждение в onboarding.
