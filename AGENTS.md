# AGENTS.md — инструкции для coding agents (Cursor)

Краткий онбординг для ИИ-агентов в репозитории **Wingmark**. Подробности — в связанных файлах; **не копируй** их сюда и **не правь** без явной просьбы пользователя (см. раздел «Документация»).

## Обзор проекта

- **Wingmark** — Android-приложение для бердвотчинга в РФ: Sound ID по голосу (**online**), ручной подбор по признакам (**offline** после каталога), журнал наблюдений, карта (MapKit online / fallback offline).
- **Статус:** MVP **v1.0** (личное использование). Облако пользовательских данных и регистрация **не в scope v1.0**.
- **Стек:** Kotlin 2.x, Jetpack Compose (Material 3), Hilt, Room, DataStore, Coroutines/Flow, Navigation Compose, WorkManager, OkHttp.
- **Пакет:** `com.wingmark.app` (app), `com.wingmark.core.*` (core-модули).

## Структура репозитория (фактическая)

Gradle-модули (`settings.gradle.kts`):

| Модуль | Назначение |
|--------|------------|
| `:app` | UI (Compose), навигация, use cases, репозитории, DI, WorkManager |
| `:core:model` | Domain-модели без Android |
| `:core:database` | Room, DAO, импорт каталога |
| `:core:audio` | Запись аудио |
| `:core:birdnet` | HTTP-клиент Sound ID (имя историческое, не on-device ML) |
| `:core:map` | Yandex MapKit / offline fallback |
| `:core:backup` | Export/import `.wingmark.zip` |
| `:core:weather` | Open-Meteo backfill |

UI и feature-логика в **`:app`** (`app/src/main/kotlin/com/wingmark/app/`). Модули `:feature:*` **не подключены** — см. [docs/PROJECT_STRUCTURE.md](./docs/PROJECT_STRUCTURE.md).

Каноничная документация: [docs/README.md](./docs/README.md) (оглавление), правила ведения — [docs/DOCS_GUIDE.md](./docs/DOCS_GUIDE.md), архитектура — [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md).

## Команды сборки и проверки

Из **корня** репозитория (нужны JDK 17+, Android SDK API 35, `local.properties` — см. [README.md](./README.md)):

```bash
# Debug APK
./gradlew :app:assembleDebug

# Юнит-тесты (как минимальный CI-чек)
./gradlew test

# Один модуль
./gradlew :core:database:testDebugUnitTest
./gradlew :app:testDebugUnitTest
```

После серии изменений в Kotlin/Gradle **запускай** `./gradlew test` (или затронутый модуль), если пользователь не указал иное.

Опциональные свойства: `gradle.properties` (`wingmark.catalogPackUrl`, `wingmark.soundIdApiBaseUrl` и т.д.), ключ MapKit — только в **`local.properties`** (не коммитить).

## Архитектура и паттерны кода

- **Clean Architecture (упрощённая):** presentation → domain → data. Подробнее: [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md).
- **MVVM + UDF:** экран Compose + `@HiltViewModel` ViewModel; состояние — `data class *UiState`, обновления через `StateFlow` / `collectAsStateWithLifecycle`.
- **DI:** Hilt-модули в `app/.../di/`, `@Inject` конструкторы, `hiltViewModel()` в Compose.
- **Навигация:** `WingmarkNavHost.kt`, маршруты — `Routes.kt`.
- **Переиспользуемый UI:** `app/.../ui/components/` (например `EmptyState`).

При добавлении экрана **следуй соседним файлам**: тот же пакет, именование `*Screen.kt` + `*ViewModel.kt`, Hilt, Material 3, тема Wingmark.

**Gradle:** версии и библиотеки — `gradle/libs.versions.toml` (version catalog). Новые зависимости добавляй через catalog, не хардкодь версии в модулях без необходимости.

**Тесты:** JUnit 4, Turbine для Flow, Robolectric/Room testing в `:core:database`; примеры — `app/src/test/`, `core/database/src/test/`. Не добавляй тесты «ради галочки» и не мокай очевидное — только по запросу или для нетривиальной логики.

## Область изменений (scope)

- **Минимальный diff:** только то, что нужно для задачи; не рефакторить и не «улучшать» соседний код без запроса.
- **Не выходить за v1.0 без явного указания:** облачная синхронизация, аккаунты, photo-ID, on-device BirdNET и т.п. — см. [docs/PRD.md](./docs/PRD.md) / [docs/ROADMAP.md](./docs/ROADMAP.md).
- **Интеграции** (Sound ID API, MapKit, каталог CDN, Open-Meteo): см. [docs/INTEGRATIONS.md](./docs/INTEGRATIONS.md); не меняй контракты API без согласования с пользователем.

## Безопасность и секреты

- **Никогда** не коммить: `local.properties`, ключи MapKit, keystore, реальные URL продакшен-API с секретами.
- **Не** вставляй в код или в diff значения ключей пользователя; используй `BuildConfig` / `local.properties` как в `app/build.gradle.kts`.
- Бэкапы `.wingmark.zip` в `.gitignore` — не добавляй пользовательские архивы в git.

## Git и коммиты

- **Коммиты и push** — только если пользователь **явно** попросил.
- Не используй `--no-verify`, force push на `main`, `git commit --amend` без явного запроса и соблюдения условий безопасности.
- Сообщения коммитов — кратко, по смыслу изменений (на русском или английском, как принято в репозитории).

## Документация, CHANGELOG и этот файл

**По умолчанию агент не обновляет:**

- файлы в **`docs/`** и корневый **`README.md`**;
- **`CHANGELOG.md`**;
- **`AGENTS.md`**.

Исключение: пользователь **прямо** просит обновить документ, changelog или AGENTS.md, либо задача **целиком** про документацию. Не дописывай «по необходимости», «заодно» или «для актуальности» после фичи — сначала код и тесты, документы только по запросу.

## Где искать контекст (читай по необходимости)

| Вопрос | Файл |
|--------|------|
| Сборка, local.properties | [README.md](./README.md) |
| Экраны и сценарии | [docs/SCREENS_AND_FLOWS.md](./docs/SCREENS_AND_FLOWS.md) |
| v1.0 Definition of Done | [docs/ROADMAP.md](./docs/ROADMAP.md) |
| Каталог / tools | [tools/README.md](./tools/README.md) |
| Ведение документации | [docs/DOCS_GUIDE.md](./docs/DOCS_GUIDE.md) |
| Эталон ViewModel + UiState | `app/.../ui/library/SightingDetailViewModel.kt` |
| Маршруты | `app/.../navigation/Routes.kt`, `WingmarkNavHost.kt` |

## Cursor: rules vs AGENTS.md

- **AGENTS.md** — общие инструкции репозитория (этот файл).
- Для постоянных узких правил (globs, always-on) используй **`.cursor/rules/*.mdc`** — коротко, одна тема на файл; см. [документацию Cursor](https://cursor.com/docs/rules).

## Язык общения

- Ответы пользователю — **на русском**, если он пишет по-русски.
- Идентификаторы в коде, комментарии в коде и строки UI — **как в существующих файлах** (в проекте преобладет русский UI и английские технические имена).
