<p align="center">
  <img
    src="assets/wingmark-readme-banner.png"
    alt="Wingmark — услышал, узнал, в дневник"
    width="920"
    style="max-width:100%;height:auto;border-radius:16px;"
  />
</p>

---

<table>
<tr>
<td width="50%">

### 🌅 Когда есть сеть

Запишите **3–10 секунд** пения — приложение предложит несколько видов-кандидатов.  
Выберите нужный → **сохраните встречу** с GPS и заметкой.

</td>
<td width="50%">

### 🌲 Когда связи нет

Скачанный **справочник ~800 видов** работает офлайн:  
поиск по названию или **короткий опрос** (размер, место, цвет…).

</td>
</tr>
</table>

> 🪶 **Wingmark v1.0** — Android для личного бердвотчинга в России.  
> Без регистрации и облака: данные на телефоне, перенос — файл **`.wingmark.zip`**.

---

## ✨ Три вкладки — три привычки

```mermaid
flowchart LR
  subgraph tabs[" "]
    A["🎙️ Определить"]
    B["📓 Мои птицы"]
    C["⚙️ Ещё"]
  end
  A -->|"запись / опрос / поиск"| S["💾 Наблюдение"]
  S --> B
  B -->|"карта, история"| B
  C -->|"справочник, бэкап"| C
```

<p align="center">
  <code>┌─────────────┬─────────────┬─────────────┐</code><br>
  <code>│  🎙️         │  📓         │  ⚙️         │</code><br>
  <code>│ Определить  │  Мои птицы  │    Ещё      │</code><br>
  <code>└─────────────┴─────────────┴─────────────┘</code>
</p>

### 🎙️ Определить

| | |
|:---:|:---|
| 🎤 **Записать пение** | Wi‑Fi / LTE → кандидаты с % уверенности → «это она» |
| 🍃 **Подобрать по признакам** | Лес без SIM → шаг за шагом сужаем список |
| 🔎 **Поиск** | Русское или научное имя — сразу в карточку или в журнал |

Любой путь сходится в одном: **📍 дата · место · заметка · (опционально) ваш аудиофайл**.

### 📓 Мои птицы

Ваша **life list** — каждый вид один раз, внутри хронология встреч.

- 🗓️ когда видели в последний раз  
- 🔢 сколько раз за сезон  
- 🗺️ карта точек *(online)* или 📌 координаты *(offline)*  

### ⚙️ Ещё

| | |
|---|---|
| 📦 **Справочник** | Скачать пакет один раз (лучше по Wi‑Fi) — картинки и тексты офлайн |
| 🌓 **Тема** | Системная · светлая · тёмная |
| 💾 **Бэкап** | Экспорт / импорт на новый телефон |
| ℹ️ **О приложении** | Благодарности BirdNET, MapKit, Open-Meteo |

При **первом запуске** 🧙 мастер объяснит online/offline, предложит справочник и спросит 🎤 + 📍.

---

## 🗓️ Один выходной — как в приложении

<table>
<tr><td>☀️ <strong>Утро, дача</strong></td><td>🎤 зарянка → ✅ вид → 💾 GPS</td></tr>
<tr><td>🌲 <strong>День, лес</strong></td><td>📵 нет SIM → 🍃 опрос → синичка → 💾</td></tr>
<tr><td>🌙 <strong>Вечер, дом</strong></td><td>🗺️ карта выходных → 💾 бэкап «на всякий»</td></tr>
</table>

---

## 📶 Офлайн и онлайн — без сюрпризов

После загрузки **📦 пакета справочника**:

| ✅ Всегда с вами | 📡 Нужен интернет |
|------------------|-------------------|
| 📓 журнал и правки | 🎤 определение по записи |
| 🔎 поиск и 🍃 опрос | 🗺️ подложка карты MapKit |
| 🖼️ карточки видов | 🌤️ погода к старым точкам (догоняет сама) |
| | 🔄 обновление справочника |

📵 Нет сети — не «ошибка», а понятная подсказка: *«запись недоступна → попробуйте подбор по признакам»*.

---

## 🚫 Пока не обещаем (v1.0)

| | |
|---|---|
| 📷 | определение **по фото** |
| 📱 | ML **целиком на телефоне** без сервера |
| ☁️ | аккаунт и sync *(есть 💾 файл бэкапа)* |
| 🔊 | чужие эталонные записи в справочнике *(только ваши)* |

🔭 Дальше по версиям → [docs/ROADMAP.md](./docs/ROADMAP.md)

---

<br>

## 🛠️ Для разработчиков

<details>
<summary><strong>Развернуть: сборка, конфиг, модули</strong></summary>

<br>

Kotlin · Jetpack Compose · Hilt · Room · Android **API 26+**

### Требования

| | |
|---|---|
| 🤖 Android Studio | [Ladybug+](https://developer.android.com/studio) |
| ☕ JDK | 17+ |
| 📱 SDK | compileSdk **35** |

🐍 Полный каталог в dev: Python 3.10+ → [tools/README.md](./tools/README.md)

### Быстрый старт

```bash
git clone <url-репозитория> Wingmark
cd Wingmark
cp local.properties.template local.properties
./gradlew :app:assembleDebug
./gradlew test
```

📦 APK: `app/build/outputs/apk/debug/app-debug.apk`

| Файл | Зачем |
|------|--------|
| `local.properties` | `sdk.dir`, опционально [MapKit key](https://yandex.com/maps-api/products/mapkit) |
| `gradle.properties` | URL каталога и Sound ID → [INTEGRATIONS.md](./docs/INTEGRATIONS.md) |

🧪 Debug без Sound ID URL — заглушка для UI.  
🖥️ Studio: **File → Open** → Run **app**; эмулятор: сеть + *Location* в Extended controls.

### Модули

| Модуль | |
|--------|---|
| `:app` | UI · navigation |
| `:core:database` | Room · catalog |
| `:core:birdnet` | Sound ID HTTP |
| `:core:audio` | запись |
| `:core:map` | MapKit |
| `:core:backup` | `.wingmark.zip` |
| `:core:weather` | Open-Meteo |

→ [PROJECT_STRUCTURE.md](./docs/PROJECT_STRUCTURE.md)

</details>

---

## 📚 Документация

| 🔍 | |
|----|---|
| 📖 Оглавление | [docs/README.md](./docs/README.md) |
| 💡 Продукт | [PRD](./docs/PRD.md) · [Экраны](./docs/SCREENS_AND_FLOWS.md) |
| 🏗️ Техника | [Architecture](./docs/ARCHITECTURE.md) · [Integrations](./docs/INTEGRATIONS.md) |
| ✍️ Как вести docs | [DOCS_GUIDE.md](./docs/DOCS_GUIDE.md) |

---

<p align="center">
  <sub>Лицензия TBD · личный проект 🪺</sub>
</p>
