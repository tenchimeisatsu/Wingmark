#!/usr/bin/env python3
"""Refresh bundled catalog families and short descriptions from repo data."""

from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
FAMILY_PATH = Path(__file__).resolve().parent / "data" / "family_ru_by_sci.json"
SPECIES_PATH = ROOT / "app" / "src" / "main" / "assets" / "catalog" / "species_ru_v1.json"
TRAITS_PATH = ROOT / "app" / "src" / "main" / "assets" / "catalog" / "traits_ru_v1.json"

FAMILY_RU_FIXES = {
    "Acrocephalidae": "Камышовковые",
    "Burhinidae": "Авдотковые",
    "Campephagidae": "Личинкоедовые",
    "Coraciidae": "Сизоворонковые",
    "Haematopodidae": "Кулики-сороки",
    "Icteridae": "Трупиаловые",
    "Laniidae": "Сорокопутовые",
    "Locustellidae": "Сверчковые",
    "Meropidae": "Щурковые",
    "Paradoxornithidae": "Суторовые",
    "Prunellidae": "Завирушковые",
    "Pteroclidae": "Рябковые",
    "Rostratulidae": "Цветные бекасы",
    "Stenostiridae": "Веерохвостковые",
    "Turnicidae": "Трёхпёрстковые",
    "Tytonidae": "Сипуховые",
}

GENUS_FAMILY_RU = {
    "Acrocephalus": "Камышовковые",
    "Arundinax": "Камышовковые",
    "Hippolais": "Камышовковые",
    "Iduna": "Камышовковые",
    "Burhinus": "Авдотковые",
    "Pericrocotus": "Личинкоедовые",
    "Coracias": "Сизоворонковые",
    "Eurystomus": "Сизоворонковые",
    "Haematopus": "Кулики-сороки",
    "Euphagus": "Трупиаловые",
    "Sturnella": "Трупиаловые",
    "Lanius": "Сорокопутовые",
    "Helopsaltes": "Сверчковые",
    "Locustella": "Сверчковые",
    "Merops": "Щурковые",
    "Paradoxornis": "Суторовые",
    "Suthora": "Суторовые",
    "Prunella": "Завирушковые",
    "Pterocles": "Рябковые",
    "Syrrhaptes": "Рябковые",
    "Rostratula": "Цветные бекасы",
    "Culicicapa": "Веерохвостковые",
    "Turnix": "Трёхпёрстковые",
    "Tyto": "Сипуховые",
}

SIZE_RU = {
    "tiny": "очень мелкая",
    "sparrow": "размером с воробья",
    "thrush": "размером с дрозда",
    "crow": "размером с ворону",
    "goose": "размером с гуся",
    "eagle": "крупная, с орла",
}
HABITAT_RU = {
    "forest": "лес",
    "field": "поля",
    "water": "водоёмы",
    "wetland": "болота",
    "urban": "города и посёлки",
    "mountain": "горы",
    "tundra": "тундра",
    "coast": "побережье",
}
COLOR_RU = {
    "white": "белая",
    "black": "чёрная",
    "gray": "серая",
    "grey": "серая",
    "brown": "бурая",
    "rufous": "рыжая",
    "yellow": "жёлтая",
    "green": "зелёная",
    "blue": "синяя",
    "red": "красная",
    "orange": "рыжая",
    "pink": "розовая",
    "multicolor": "пёстрая",
}
BEAK_RU = {
    "thin": "тонкий клюв",
    "medium": "средний клюв",
    "thick": "толстый клюв",
    "hooked": "крючковатый клюв",
    "flat": "уплощённый клюв",
    "long": "длинный клюв",
    "crossbill": "перекрещённый клюв",
}
STATUS_RU = {
    "nesting": "Гнездится в России",
    "migrant": "Встречается на пролёте",
    "vagrant": "Редкий залётный вид",
    "extinct_local": "В регионе больше не гнездится",
}


def join_ru(items: list[str]) -> str:
    if not items:
        return ""
    if len(items) == 1:
        return items[0]
    if len(items) == 2:
        return f"{items[0]} и {items[1]}"
    return ", ".join(items[:-1]) + f" и {items[-1]}"


def describe(species: dict, traits: dict[str, list[str]]) -> str:
    name = species["common_name_ru"]
    scientific = species["scientific_name"]
    family = species["family_ru"]
    status = STATUS_RU.get(species["breeding_status"], "Вид из списка птиц России")
    parts = [f"{name} ({scientific}) — {family}. {status}."]

    size_vals = [SIZE_RU[v] for v in traits.get("size", []) if v in SIZE_RU]
    if size_vals:
        parts.append(f"Птица {join_ru(size_vals)}.")

    habitats = [HABITAT_RU[v] for v in traits.get("habitat", []) if v in HABITAT_RU]
    if habitats:
        parts.append(f"Держится: {join_ru(habitats)}.")

    colors = [COLOR_RU[v] for v in traits.get("primary_color", []) if v in COLOR_RU]
    if colors:
        parts.append(f"Основная окраска {join_ru(colors)}.")

    beaks = [BEAK_RU[v] for v in traits.get("beak_shape", []) if v in BEAK_RU]
    if beaks:
        parts.append(f"Клюв: {beaks[0].replace(' клюв', '')}.")

    return " ".join(parts)


def main() -> None:
    family_ru = json.loads(FAMILY_PATH.read_text(encoding="utf-8"))
    family_ru.update(FAMILY_RU_FIXES)
    FAMILY_PATH.write_text(
        json.dumps(family_ru, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )

    traits_doc = json.loads(TRAITS_PATH.read_text(encoding="utf-8"))
    traits_by_id = {
        row["species_id"]: row.get("traits", {})
        for row in traits_doc.get("species_traits", [])
    }

    catalog = json.loads(SPECIES_PATH.read_text(encoding="utf-8"))
    catalog["catalog_version"] = "ru_v4"
    for species in catalog["species"]:
        genus = species["scientific_name"].split()[0]
        if genus in GENUS_FAMILY_RU:
            species["family_ru"] = GENUS_FAMILY_RU[genus]
        species["description_short"] = describe(
            species,
            traits_by_id.get(species["id"], {}),
        )

    SPECIES_PATH.write_text(
        json.dumps(catalog, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print(f"Updated {len(catalog['species'])} species, version={catalog['catalog_version']}")


if __name__ == "__main__":
    main()
