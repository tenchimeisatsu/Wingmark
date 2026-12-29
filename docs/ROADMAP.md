# Roadmap

План версий Wingmark. **v1.0** — личное использование, октябрь 2026.

## v1.0 — Definition of Done ✅

| Критерий | Статус |
|----------|--------|
| 3 таба: Определить, Мои птицы, Ещё | ✅ |
| Sound ID online + offline UX + ручной поиск | ✅ |
| Справочник offline после загрузки pack | ✅ |
| Manual wizard + FTS search | ✅ |
| Life list, sightings CRUD, карта online | ✅ |
| Export/import `.wingmark.zip` | ✅ |
| First-run wizard | ✅ |
| Open-Meteo backfill | ✅ |
| $0 инфраструктура (выбранные интеграции) | ✅ |
| Без регистрации | ✅ |

История разработки (foundation → journal → sound → manual → polish) завершена; детали фаз не дублируем — см. CHANGELOG.

---

## v1.1 — Optional cloud (без audio sync)

**Precondition:** Spark/Firestore достаточно, без Blaze и Storage.

- Google Sign-In (Firebase Auth Spark)
- Firestore sync sightings JSON **без audio**
- Conflict resolution LWW

Обновить [OFFLINE_AND_SYNC.md](./OFFLINE_AND_SYNC.md) и PRD при старте работ.

---

## v1.2 — Social prep

- Invite-only accounts
- Read-only share link на life list
- Импорт `.wav` с диска (не только микрофон)

---

## v2.0 — iOS

- SwiftUI клиент
- Общий формат бэкапа v1
- Тот же online Sound ID API + catalog pack

---

## Риски (актуальные)

| Риск | Митигация |
|------|-----------|
| Sound ID hosting / качество на ДВ | RU post-filter, ручной wizard |
| OSM tile policy | Fallback: координаты без тайлов |
| Traits coverage | catalog-builder 70% gate + overrides |
| Размер catalog pack | Wi‑Fi prompt, webp |

---

## Следующие шаги для разработчика

1. Сборка — [README.md](../README.md).
2. Каталог — [tools/README.md](../tools/README.md).
3. Scope изменений — [PRD.md](./PRD.md) + [AGENTS.md](../AGENTS.md).
