# AGENTS.md — инструкции для coding agents

Краткий онбординг для ИИ-агентов в репозитории **Wingmark**. Подробности — в связанных файлах. Личные решения владельца проекта сюда не копируются.

## Обзор проекта

- **Wingmark** — Android-приложение для наблюдения за птицами в РФ: определение по пению (**online**), ручной подбор по признакам (**offline**), справочник, журнал встреч, карта OpenStreetMap при сети.
- Данные журнала хранятся на телефоне. Регистрации и облака пользовательских данных нет.
- **Стек:** Kotlin 2.x, Jetpack Compose (Material 3), Hilt, Room, DataStore, Coroutines/Flow, Navigation Compose, WorkManager, OkHttp.
- **Пакет:** `com.wingmark.app` (app), `com.wingmark.core.*` (core-модули).
- **Лицензия:** GNU GPL v3. Правообладатель: Artyom Kondratyev.

## Структура репозитория

Gradle-модули (`settings.gradle.kts`):

| Модуль | Назначение |
|--------|------------|
| `:app` | UI (Compose), навигация, use cases, репозитории, DI, WorkManager |
| `:core:model` | Domain-модели без Android |
| `:core:database` | Room, DAO, импорт каталога |
| `:core:audio` | Запись аудио |
| `:core:birdnet` | HTTP-клиент определения по пению (имя историческое, не on-device ML) |
| `:core:map` | OpenStreetMap / запасной режим без карты |
| `:core:backup` | Export/import `.wingmark.zip` |
| `:core:weather` | Open-Meteo backfill |

UI и feature-логика в **`:app`** (`app/src/main/kotlin/com/wingmark/app/`). Модули `:feature:*` **не подключены** — см. [docs/PROJECT_STRUCTURE.md](./docs/PROJECT_STRUCTURE.md).

Оглавление документации: [docs/README.md](./docs/README.md). Сборка для людей: [README.md](./README.md) и [CONTRIBUTING.md](./CONTRIBUTING.md).

Карта в приложении — OpenStreetMap через osmdroid, без ключа API.

## Команды сборки и проверки

Из **корня** репозитория (нужны JDK 17+, Android SDK API 35, `local.properties`):

```bash
./gradlew :app:assembleDebug
./gradlew test
./gradlew :core:database:testDebugUnitTest
./gradlew :app:testDebugUnitTest
```

После серии изменений в Kotlin/Gradle **запускай** `./gradlew test` (или затронутый модуль), если пользователь не указал иное. Сломанная сборка или упавший тест не считаются готовым результатом.

Необязательные URL: `gradle.properties` (`wingmark.catalogPackUrl`, `wingmark.soundIdApiBaseUrl` и т.д.). Ключ выпуска, пароли и `sdk.dir` — только в **`local.properties`** или переменных окружения, не в git.

## Архитектура и паттерны кода

- **Clean Architecture (упрощённая):** presentation → domain → data. Подробнее: [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md).
- **MVVM + UDF:** экран Compose + `@HiltViewModel` ViewModel; состояние — `data class *UiState`, обновления через `StateFlow` / `collectAsStateWithLifecycle`.
- **DI:** Hilt-модули в `app/.../di/`, `@Inject` конструкторы, `hiltViewModel()` в Compose.
- **Навигация:** `WingmarkNavHost.kt`, маршруты — `Routes.kt`.
- **Переиспользуемый UI:** `app/.../ui/components/`.

При добавлении экрана **следуй соседним файлам**: тот же пакет, именование `*Screen.kt` + `*ViewModel.kt`, Hilt, Material 3, тема Wingmark.

**Gradle:** версии и библиотеки — `gradle/libs.versions.toml`. Новые зависимости добавляй через catalog.

**Тесты:** JUnit 4, Turbine для Flow, Robolectric/Room testing в `:core:database`. Не добавляй тесты «ради галочки».

## Область изменений

- **Минимальный diff:** только то, что нужно для задачи.
- Не добавляй облачную синхронизацию, аккаунты, определение по фото и on-device ML без явного указания.
- Не меняй контракты внешних API без согласования. Интеграции: [docs/INTEGRATIONS.md](./docs/INTEGRATIONS.md).

## Безопасность и секреты

- **Никогда** не коммить: `local.properties`, keystore, пароли, ключи API, релизный ключ.
- **Не** вставляй в код, diff или отчёт значения секретов.
- Ключ выпуска хранится вне репозитория. Не генерируй его в дереве проекта.
- Бэкапы `.wingmark.zip` в `.gitignore` — не добавляй пользовательские архивы в git.

## Git и коммиты

- Коммиты и push — только если пользователь явно попросил.
- Не используй `--no-verify`, force push на `main` и перепись истории без явного запроса.
- Сообщения коммитов — кратко, по смыслу изменений.

## Документация

По умолчанию **не** обновляй `docs/`, корневой `README.md`, `CHANGELOG.md` и этот файл после обычной фичи. Исключение: пользователь прямо просит, либо задача целиком про документацию или подготовку репозитория.

## Где искать контекст

| Вопрос | Файл |
|--------|------|
| Сборка | [README.md](./README.md), [CONTRIBUTING.md](./CONTRIBUTING.md) |
| Экраны и сценарии | [docs/SCREENS_AND_FLOWS.md](./docs/SCREENS_AND_FLOWS.md) |
| Каталог / tools | [tools/README.md](./tools/README.md) |
| Эталон ViewModel + UiState | `app/.../ui/library/SightingDetailViewModel.kt` |
| Маршруты | `app/.../navigation/Routes.kt`, `WingmarkNavHost.kt` |

## Язык

- Ответы пользователю — на русском, если он пишет по-русски.
- Идентификаторы в коде — на английском. Строки UI — на русском, как в существующих файлах.
