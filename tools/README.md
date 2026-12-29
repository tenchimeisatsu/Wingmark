# Dev tools (Wingmark)

Сборка JSON каталога для приложения. Продуктовая документация — [docs/README.md](../docs/README.md); правила traits — [docs/MANUAL_IDENTIFICATION.md](../docs/MANUAL_IDENTIFICATION.md).

## catalog-builder

Собирает `app/src/main/assets/catalog/species_ru_v1.json` и `traits_ru_v1.json` — список птиц России и признаки ручного подбора.

**Источники с открытыми лицензиями:**

- [Wikipedia: List of birds of Russia](https://en.wikipedia.org/wiki/List_of_birds_of_Russia) и [Список птиц России](https://ru.wikipedia.org/wiki/Список_птиц_России) — чеклист, статус и русские имена. Текст Wikipedia: CC BY-SA.
- [Wikidata](https://www.wikidata.org/) — стабильный идентификатор вида, семейство и отряд. Данные Wikidata: CC0.

Каталог больше не использует таксономию eBird и коды eBird.

### Requirements

- Python 3.10+
- Сеть при первой сборке: Wikipedia и Wikidata

### Generate catalog

Из корня репозитория:

```bash
python3 tools/catalog-builder/build_catalog.py
python3 tools/catalog-builder/build_traits.py
python3 tools/catalog-builder/refresh_bundled_catalog.py
```

`build_traits.py` читает JSON видов и пишет `traits_ru_v1.json`. Падает, если покрытие MVP (`size` + `habitat` + `primary_color`) ниже 70%.

Кэш Wikidata: `tools/catalog-builder/data/.cache_wikidata_taxa.json` (не коммитить). Повтор без сети:

```bash
python3 tools/catalog-builder/build_catalog.py --skip-download
```

### Output validation

Скрипт проверяет форму JSON и уникальные `id`. Поле `ebird_code` совпадает с `id`: это сохранённый ключ журнала 1.0, не выгрузка таксономии eBird.

После обновления assets:

```bash
./gradlew :app:assembleDebug
./gradlew test
```
