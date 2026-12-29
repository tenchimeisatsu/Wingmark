# Документация Wingmark

Wingmark — Android-приложение для бердвотчинга в РФ: журнал наблюдений, офлайн-справочник (~800 видов после загрузки пакета), ручной подбор по признакам и определение по голосу **только при наличии сети**.

**Статус:** MVP **v1.0** (личное использование, октябрь 2026). Критерии — [ROADMAP.md](./ROADMAP.md#v10--definition-of-done).

Сборка и первый запуск — в [README.md](../README.md). Правила поддержки этой папки — [DOCS_GUIDE.md](./DOCS_GUIDE.md).

---

## Быстрый выбор

| Вы | Начните с |
|----|-----------|
| Новый разработчик | [README.md](../README.md) → [PROJECT_STRUCTURE.md](./PROJECT_STRUCTURE.md) → [ARCHITECTURE.md](./ARCHITECTURE.md) |
| Продукт / scope | [PRD.md](./PRD.md) |
| UI и сценарии | [SCREENS_AND_FLOWS.md](./SCREENS_AND_FLOWS.md) → [DESIGN_SYSTEM.md](./DESIGN_SYSTEM.md) |
| Данные и офлайн | [DATABASE.md](./DATABASE.md) → [OFFLINE_AND_SYNC.md](./OFFLINE_AND_SYNC.md) |
| Ручной определитель | [MANUAL_IDENTIFICATION.md](./MANUAL_IDENTIFICATION.md) |
| API и ключи | [INTEGRATIONS.md](./INTEGRATIONS.md) |
| Каталог видов (dev) | [tools/README.md](../tools/README.md) |
| ИИ-агент в репозитории | [AGENTS.md](../AGENTS.md) |

---

## Оглавление

### Продукт

| Документ | Содержание |
|----------|------------|
| [PRD.md](./PRD.md) | Видение, аудитория, scope v1.0, user stories, NFR |
| [ROADMAP.md](./ROADMAP.md) | v1.0 (готово), v1.1+, риски |
| [SCREENS_AND_FLOWS.md](./SCREENS_AND_FLOWS.md) | Табы, экраны, маршруты, offline/online |

### Техника

| Документ | Содержание |
|----------|------------|
| [ARCHITECTURE.md](./ARCHITECTURE.md) | Слои, модули Gradle, Sound ID, карта, погода |
| [PROJECT_STRUCTURE.md](./PROJECT_STRUCTURE.md) | Дерево репозитория и пакеты `com.wingmark.*` |
| [DATABASE.md](./DATABASE.md) | Room v2, FTS, запросы life list |
| [MANUAL_IDENTIFICATION.md](./MANUAL_IDENTIFICATION.md) | Wizard, traits, фильтр |
| [OFFLINE_AND_SYNC.md](./OFFLINE_AND_SYNC.md) | Пакет каталога, `.wingmark.zip`, workers |
| [INTEGRATIONS.md](./INTEGRATIONS.md) | OpenStreetMap, Nominatim, WildEcho, Open-Meteo |

### UI

| Документ | Содержание |
|----------|------------|
| [DESIGN_SYSTEM.md](./DESIGN_SYSTEM.md) | Material 3, палитра, компоненты |

### Мета

| Документ | Содержание |
|----------|------------|
| [DOCS_GUIDE.md](./DOCS_GUIDE.md) | Как не засорять документацию |

---

## Продуктовые принципы (v1.0)

1. **$0** — только бесплатные тарифы или graceful degradation ([INTEGRATIONS.md](./INTEGRATIONS.md)).
2. **Офлайн в поле** — журнал, поиск по имени, ручной wizard, карточки видов **после** загрузки пакета каталога.
3. **Sound ID — только online**; без сети — понятный UX и переход в ручной поиск.
4. **Без фото-ID**, без on-device ML в v1.0.
5. **Нет аккаунта и облака пользователя** в v1.0; перенос — экспорт/импорт бэкапа.

---

## Глоссарий

| Термин | Значение |
|--------|----------|
| **Sighting** | Одно наблюдение: вид, время, место, заметка, опционально аудио и погода |
| **Life list** | Виды, которые пользователь хотя бы раз сохранил в журнал (агрегат по sightings) |
| **Catalog pack** | ZIP со справочником: species, traits, иллюстрации — не входит в пользовательский бэкап |
| **Sound ID** | HTTP-анализ записи с микрофона (модуль `:core:birdnet`, имя историческое) |
| **Trait** | Поле ручного фильтра (`size`, `habitat`, …) — см. [MANUAL_IDENTIFICATION.md](./MANUAL_IDENTIFICATION.md) |
