# Ручной определитель

Сокращение чеклиста РФ (~800 видов) до короткого списка **без интернета** после загрузки пакета каталога. Реализация: `SpeciesFilterEngine`, UI — `ManualWizardScreen`, ключи — `SpeciesTraitKeys`.

## UX

- Каждый шаг **можно пропустить**.
- Всегда виден **счётчик** оставшихся видов.
- В любой момент — **поиск по названию** (FTS на hub «Определить»).
- Не более **6 шагов**; дальше — список результатов.

На первом шаге — disclaimer: молодые птицы, половой dimorphism, гибриды; редкие залёты — через полный текстовый поиск.

## Шаги wizard (v1.0)

Порядок задан в `ManualWizardSteps.all` (size + habitat дают основной отсев):

| # | Key | UI | Пример значений |
|---|-----|-----|-----------------|
| 1 | `size` | single | `tiny`, `sparrow`, `thrush`, `crow`, `goose`, `eagle` |
| 2 | `habitat` | multi | `forest`, `wetland`, `water`, `field`, `urban`, `mountain`, `tundra` |
| 3 | `primary_color` | multi | `black`, `white`, `brown`, `gray`, `green`, `blue`, `red`, `yellow`, `orange`, `multicolor` |
| 4 | `beak_shape` | single | `thin`, `medium`, `hooked`, `flat`, `crossbill` |
| 5 | `leg_color` | single, optional | `dark`, `yellow`, `pink`, `green` |
| 6 | `season_hint` | single, optional | `breeding`, `winter`, `migration`, `any` |

## Модель traits

Один вид — 1..N значений на ключ в таблице `species_traits`:

```json
{
  "species_id": "eurbla",
  "traits": {
    "size": ["sparrow"],
    "habitat": ["forest", "urban", "field"],
    "primary_color": ["black", "yellow"],
    "beak_shape": ["medium"]
  }
}
```

### Контент для MVP

| Приоритет | Источник |
|-----------|----------|
| 1 | `tools/catalog-builder/build_traits.py` — эвристики order/family + overrides |
| 2 | Ручная правка топ-видов в `species_traits_overrides.json` |
| 3 | Постепенное обогащение по feedback |

**Критерий качества каталога:** ≥ **70%** видов имеют `size` + `habitat` + хотя бы один `primary_color` (скрипт падает, если ниже).

Пересборка JSON: [tools/README.md](../tools/README.md).

## Алгоритм

- **Multi-select на шаге** — OR (вид подходит, если trait пересекается с любым выбранным значением).
- **Между шагами** — AND (все непустые шаги должны выполняться).
- Пустой шаг (пропуск) не ограничивает.

```kotlin
// SpeciesFilterEngine — та же семантика
all.filter { id ->
  state.selections.all { (key, chosen) ->
    chosen.isEmpty() || speciesTraits[id, key].intersects(chosen)
  }
}
```

## Связь с Sound ID

На экране результатов Sound ID — **«Уточнить вручную»**: wizard с pre-filter по top кандидатам (пересечение множеств species id). Если pre-filter пуст — полный чеклист.

## Карточка вида

Статус гнездования, среда из traits, `description_short`, иллюстрация offline. Эталонные записи xeno-canto — **не** в v1.0; проигрывание **своей** записи наблюдения — да.

## Ограничения

- Подвиды в UI **не различаем** (одна строка на species sensu eBird).
- Unit-тесты фильтра — фиксированные кейсы (синица, ворон, цапля) в `app/src/test/` (по мере поддержки).
