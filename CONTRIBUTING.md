# Как участвовать в разработке Wingmark

Спасибо, что хотите помочь. Ниже — как собрать проект, предложить правку и сообщить об ошибке.

English version: [CONTRIBUTING.en.md](./CONTRIBUTING.en.md)

Участвуя в проекте, вы соглашаетесь с [правилами поведения](./CODE_OF_CONDUCT.md). Уязвимости безопасности описывайте так, как указано в [SECURITY.md](./SECURITY.md), а не в открытой задаче.

## Что это за проект

Wingmark — бесплатное Android-приложение для наблюдения за птицами в России. Журнал хранится на телефоне. Рекламы, подписок и аккаунтов нет.

Исходный код распространяется на условиях GNU GPL v3. Сторонние библиотеки и данные перечислены в [NOTICE](./NOTICE). Отправляя правку, вы соглашаетесь, что она войдёт в проект на той же лицензии.

## Как собрать

Нужны JDK 17+, Android SDK с API 35 и Git.

```bash
git clone https://github.com/tenchimeisatsu/Wingmark.git
cd Wingmark
cp local.properties.template local.properties
```

В `local.properties` укажите путь к SDK, например:

```properties
sdk.dir=/path/to/Android/sdk
```

Затем:

```bash
./gradlew :app:assembleDebug
./gradlew test
```

Debug APK появится в `app/build/outputs/apk/debug/app-debug.apk`.

Карта OpenStreetMap ключа не требует. Если не задан `wingmark.soundIdApiBaseUrl`, определение по пению идёт через публичный сервис WildEcho. Необязательные URL каталога и сервиса определения можно задать в `gradle.properties`.

Файл `local.properties`, keystore и пароли в git не добавляйте.

## Как предложить правку

1. Если изменение крупное или меняет поведение приложения, сначала откройте задачу и коротко опишите замысел.
2. Сделайте отдельную ветку от актуального `main`.
3. Меняйте только то, что нужно для задачи. Соседний код без нужды не переписывайте.
4. Сохраните стиль соседних файлов: Kotlin, Jetpack Compose, Hilt, состояние экрана в `*UiState`.
5. Запустите `./gradlew test`. Если правка затрагивает сборку приложения, соберите и `:app:assembleDebug`.
6. Откройте pull request. Опишите, что изменилось и как это проверить.

Правка не считается готовой, пока не проходят сборка и `./gradlew test`.

Сообщения коммитов пишите коротко и по делу, на русском или английском.

## Куда писать об ошибке

Обычные ошибки и предложения — в [Issues](https://github.com/tenchimeisatsu/Wingmark/issues).

Полезно указать:

- версию приложения или коммит;
- модель телефона и версию Android;
- что вы сделали, что ожидали и что произошло;
- шаги, по которым ошибку можно повторить.

Не прикладывайте чужие персональные данные, ключи, пароли и полный журнал встреч, если без них можно обойтись.

## Подпись выпуска

Ключ выпуска хранится вне репозитория. Его не генерируют в дереве проекта и не коммитят.

Для локальной release-сборки задайте свойства в `local.properties`, в `-P` Gradle **или** в переменных окружения:

| `local.properties` / `-P` | Переменная окружения | Смысл |
|---------------------------|----------------------|--------|
| `wingmark.releaseStoreFile` | `WINGMARK_RELEASE_STORE_FILE` | путь к keystore вне репозитория |
| `wingmark.releaseStorePassword` | `WINGMARK_RELEASE_STORE_PASSWORD` | пароль хранилища |
| `wingmark.releaseKeyAlias` | `WINGMARK_RELEASE_KEY_ALIAS` | имя ключа |
| `wingmark.releaseKeyPassword` | `WINGMARK_RELEASE_KEY_PASSWORD` | пароль ключа |

Если все четыре значения заданы и файл keystore существует, `./gradlew :app:assembleRelease` подпишет APK этим ключом. Если значений нет, release-сборка останется без ключа выпуска.

Для GitHub Actions ключ и пароли задаются только секретами репозитория:

| Секрет | Смысл |
|--------|--------|
| `WINGMARK_RELEASE_STORE_BASE64` | keystore в Base64 |
| `WINGMARK_RELEASE_STORE_PASSWORD` | пароль хранилища |
| `WINGMARK_RELEASE_KEY_ALIAS` | имя ключа |
| `WINGMARK_RELEASE_KEY_PASSWORD` | пароль ключа |

Workflow `.github/workflows/release.yml` читает эти секреты и не хранит ключ в репозитории.

Необязательно для обычной debug-сборки:

| `local.properties` | Переменная окружения |
|--------------------|----------------------|
| `wingmark.debugStoreFile` | `WINGMARK_DEBUG_STORE` |

Если debug keystore не указан, используется стандартный debug-ключ Android SDK.

Секреты GitHub Actions задаются только в настройках репозитория, не в файлах проекта.

## Документация

Продуктовые и технические заметки лежат в [`docs/`](./docs/README.md). Часть внутренних документов ещё описывает ранний вариант карты. Для сборки и карты ориентируйтесь на этот файл и на корневой README: сейчас используется OpenStreetMap без ключа API.
