# Экраны и сценарии

Навигация и UX v1.0. Маршруты — `app/.../navigation/Routes.kt`, граф — `WingmarkNavHost.kt`.

## Оболочка приложения

```text
AppRoot
├── firstRunCompleted == false → FirstRunWizardScreen
└── true → WingmarkNavHost (BottomBar)
```

**First-run:** приветствие online/offline, загрузка/импорт справочника, разрешения (микрофон, геолокация) → основной UI.

## Bottom navigation

| Tab | Route | Стартовый экран |
|-----|-------|-----------------|
| Определить | `identify` | `identify/search` |
| Мои птицы | `library` | life list |
| Ещё | `more` | список разделов |

Nested routes скрывают bottom bar, когда пользователь уходит с top-level destination (см. `showBottomBar` в NavHost).

## Tab «Определить»

### Hub: SpeciesSearch (`identify/search`)

Единая точка входа (вместо отдельного IdentifyHome):

| Элемент | Действие |
|---------|----------|
| «Записать пение» | → `identify/sound-record` |
| «Подобрать по признакам» | → `identify/manual-wizard` |
| Поле поиска | FTS по каталогу; tap вида → `SaveSightingSheet` |

### SoundRecord → SoundResults

```mermaid
stateDiagram-v2
  [*] --> Idle
  Idle --> Recording: record
  Recording --> Processing: stop
  Processing --> Results: success
  Processing --> Error: fail
  Results --> SaveSighting: confirm_species
  Results --> ManualWizard: refine
  Error --> Idle: retry
```

- Визуализация уровня, таймер, подсказка 3–10 с.
- Без сети — сообщение + CTA ручной поиск / справочник.
- Результаты: top-5, confidence, «Это она» / «Уточнить вручную» / поиск.

### ManualWizard (`identify/manual-wizard`)

- Stepper, chips, «Пропустить» на шагах.
- Счётчик оставшихся видов.
- Финал — список → выбор → `SaveSightingSheet`.
- Ссылка «Искать по названию» → pop к search.

### SaveSightingSheet (modal)

Из любого пути после выбора вида: дата/время, GPS, заметка, toggle сохранения аудио (если из Sound ID).

## Tab «Мои птицы»

| Экран | Route | Содержание |
|-------|-------|------------|
| Life list | `library` | Виды с count и last seen; empty → CTA «Определить» |
| Species detail | `library/species/{speciesId}` | Встречи, карта, «О виде» |
| Sighting detail | `library/sighting/{sightingId}` | Карта pin, note, audio, edit/delete |

**MapAll** (все точки на одной карте) — не отдельный экран v1.0; точки на карте вида и в детали наблюдения.

## Tab «Ещё»

| Пункт | Route | Назначение |
|-------|-------|------------|
| Справочник | `more/catalog` | Версия, загрузка/удаление пакета |
| Настройки | `more/settings` | Тема: system / light / dark |
| Экспорт | `more/export` | `.wingmark.zip` |
| Импорт | `more/import` | Merge/replace |
| О приложении | `more/about` | Лицензии, credits (WildEcho, OpenStreetMap, Open-Meteo), ссылка на конфиденциальность |

## Offline / online

| Функция | Offline (каталог загружен) | Online |
|---------|---------------------------|--------|
| Sound ID | ❌ | ✅ |
| Поиск + wizard + карточки | ✅ | ✅ |
| Save sighting | ✅ | ✅ |
| Map tiles | координаты | ✅ OpenStreetMap |
| Reverse geocode | coords / cache | ✅ |
| Погода на sighting | позже worker | ✅ backfill |
| Обновление каталога | ❌ | ✅ |

**OfflineBanner** — non-blocking под top bar при отсутствии сети.

## Accessibility (v1.0)

- `contentDescription` на icon-only кнопках (запись).
- Крупные touch targets (Material).
- Dark theme — см. [DESIGN_SYSTEM.md](./DESIGN_SYSTEM.md).

## Будущее

- Deep link `wingmark://species/{id}` — не в v1.0.
