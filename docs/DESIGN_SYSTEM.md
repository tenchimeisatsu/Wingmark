# Design system

Material 3, палитра «nature-tech» — реализация в `app/.../ui/theme/` (`Color.kt`, `Theme.kt`, `Type.kt`).

## Направление

Чистый, воздушный UI без копирования Merlin/iNaturalist. Акцент на имена видов, даты, карту — не декоративные текстуры.

## Цвета

Fallback (без dynamic color):

| Role | Light | Dark |
|------|-------|------|
| Primary | `#2D6A4F` | `#52B788` |
| Secondary | `#40916C` | `#74C69D` |
| Tertiary | `#D4A373` | `#E9C46A` |
| Surface | `#F8FAF9` | `#121816` |

**Sound record strip:** `#E8F5E9` (light) / `#1B4332` (dark) — `SoundWaveformStripLight/Dark`.

Тема: System / Light / Dark — DataStore, экран «Настройки».

## Типографика

- Имя вида: `headlineMedium`, Bold.
- Latin: `bodyMedium`, italic, `onSurfaceVariant`.
- Meta (дата, GPS): `labelLarge`.
- Шрифт: системный Roboto (M3 defaults).

## Layout

- Базовая сетка **8 dp**; горизонтальные отступы экрана **16 dp** (24 dp на ширине &gt; 600 dp).
- Bottom bar не перекрывает waveform на экране записи.

## Компоненты в коде

| Компонент | Файл / usage |
|-----------|----------------|
| `EmptyState` | Пустые списки |
| `OfflineBanner` | Нет сети |
| `ConfidenceChip` | Sound ID % |
| `SpeciesRow` | Списки видов |
| `FilterChipGroup` | Manual wizard (chips в screen) |
| Top bars | Material3 `TopAppBar` на экранах «Ещё» |

Планируемые имена из ранних черновиков (`WingmarkTopBar`, `RecordButton`) — использовать при выделении в shared components.

## Motion

- Start/stop record: ~200 ms scale.
- Шаг wizard: horizontal slide ~300 ms.
- `animateContentSize` для раскрывающихся карточек результатов.

## Иконки

Material Symbols Outlined (`Mic`, `Eco`, `Search`, …). Placeholder вида без thumbnail — `nest_eco` или миниатюра из каталога.

## Карта

Pins — primary; selected — tertiary ring. Не перекрывать область логотипа Яндекса.

## Empty & errors

Тон спокойный, без восклицаний. Одна primary action («Повторить», «Ручной поиск»).

## Accessibility

- Конtrast ≥ WCAG AA на surface.
- Confidence — всегда число %, не только цвет.
- `contentDescription` на icon-only controls.

## Локализация

MVP: русский UI (`values/strings.xml`); латинские названия видов не переводятся.
