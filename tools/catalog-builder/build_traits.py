#!/usr/bin/env python3
"""Build traits_ru_v1.json from species_ru_v1.json (semi-automatic heuristics + overrides)."""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
DEFAULT_SPECIES = (
    SCRIPT_DIR.parent.parent
    / "app"
    / "src"
    / "main"
    / "assets"
    / "catalog"
    / "species_ru_v1.json"
)
DEFAULT_OUTPUT = DEFAULT_SPECIES.parent / "traits_ru_v1.json"
OVERRIDES_PATH = SCRIPT_DIR / "data" / "species_traits_overrides.json"

REQUIRED_TRAIT_KEYS = ("size", "habitat", "primary_color")
MVP_COVERAGE_RATIO = 0.70

# --- Heuristic maps (order / family_ru / genus) ---

ORDER_DEFAULTS: dict[str, dict[str, list[str]]] = {
    "Passeriformes": {
        "size": ["sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["thin"],
    },
    "Charadriiformes": {
        "size": ["crow"],
        "habitat": ["wetland", "water", "field"],
        "primary_color": ["gray"],
        "beak_shape": ["medium"],
    },
    "Anseriformes": {
        "size": ["goose"],
        "habitat": ["water", "wetland"],
        "primary_color": ["brown"],
        "beak_shape": ["flat"],
    },
    "Accipitriformes": {
        "size": ["eagle"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["hooked"],
    },
    "Falconiformes": {
        "size": ["crow"],
        "habitat": ["field", "forest"],
        "primary_color": ["gray"],
        "beak_shape": ["hooked"],
    },
    "Strigiformes": {
        "size": ["crow"],
        "habitat": ["forest"],
        "primary_color": ["brown"],
        "beak_shape": ["hooked"],
    },
    "Piciformes": {
        "size": ["sparrow"],
        "habitat": ["forest"],
        "primary_color": ["black"],
        "beak_shape": ["medium"],
    },
    "Columbiformes": {
        "size": ["sparrow"],
        "habitat": ["forest", "urban"],
        "primary_color": ["gray"],
        "beak_shape": ["medium"],
    },
    "Galliformes": {
        "size": ["crow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["medium"],
    },
    "Gruiformes": {
        "size": ["crow"],
        "habitat": ["wetland", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["medium"],
    },
    "Pelecaniformes": {
        "size": ["goose"],
        "habitat": ["water", "wetland"],
        "primary_color": ["white"],
        "beak_shape": ["flat"],
    },
    "Suliformes": {
        "size": ["goose"],
        "habitat": ["water"],
        "primary_color": ["black"],
        "beak_shape": ["hooked"],
    },
    "Procellariiformes": {
        "size": ["goose"],
        "habitat": ["water"],
        "primary_color": ["gray"],
        "beak_shape": ["hooked"],
    },
    "Coraciiformes": {
        "size": ["sparrow"],
        "habitat": ["forest", "wetland"],
        "primary_color": ["blue"],
        "beak_shape": ["medium"],
    },
    "Cuculiformes": {
        "size": ["crow"],
        "habitat": ["forest"],
        "primary_color": ["gray"],
        "beak_shape": ["medium"],
    },
    "Caprimulgiformes": {
        "size": ["sparrow"],
        "habitat": ["forest"],
        "primary_color": ["gray"],
        "beak_shape": ["medium"],
    },
    "Apodiformes": {
        "size": ["sparrow"],
        "habitat": ["forest", "urban"],
        "primary_color": ["black"],
        "beak_shape": ["thin"],
    },
    "Ciconiiformes": {
        "size": ["goose"],
        "habitat": ["wetland", "field"],
        "primary_color": ["white"],
        "beak_shape": ["flat"],
    },
}

FAMILY_PATCHES: dict[str, dict[str, list[str]]] = {
    "Вороновые": {
        "size": ["crow"],
        "habitat": ["forest", "field", "urban"],
        "primary_color": ["black"],
    },
    "Синицевые": {
        "size": ["tiny"],
        "habitat": ["forest", "urban"],
        "primary_color": ["yellow", "green"],
        "beak_shape": ["thin"],
    },
    "Дятловые": {
        "size": ["sparrow"],
        "habitat": ["forest"],
        "primary_color": ["black", "white"],
        "beak_shape": ["medium"],
    },
    "Вьюрковые": {
        "size": ["sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["yellow", "green"],
    },
    "Овсянковые": {
        "size": ["sparrow"],
        "habitat": ["field", "wetland"],
        "primary_color": ["brown", "yellow"],
    },
    "Дроздовые": {
        "size": ["thrush"],
        "habitat": ["forest"],
        "primary_color": ["brown"],
    },
    "Мухоловковые": {
        "size": ["sparrow"],
        "habitat": ["forest", "wetland"],
        "primary_color": ["gray", "brown"],
    },
    "Жаворонковые": {
        "size": ["sparrow"],
        "habitat": ["field"],
    },
    "Утиные": {
        "size": ["goose"],
        "habitat": ["water", "wetland"],
        "primary_color": ["brown"],
        "beak_shape": ["flat"],
    },
    "Цаплевые": {
        "size": ["crow"],
        "habitat": ["wetland", "water"],
        "primary_color": ["gray", "white"],
        "beak_shape": ["flat"],
    },
    "Чайковые": {
        "size": ["crow"],
        "habitat": ["water", "wetland"],
        "primary_color": ["white", "gray"],
    },
    "Ястребиные": {
        "size": ["eagle"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["hooked"],
    },
    "Совиные": {
        "size": ["crow"],
        "habitat": ["forest"],
        "primary_color": ["brown"],
    },
    "Фазановые": {
        "size": ["crow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown"],
    },
    "Аистовые": {
        "size": ["goose"],
        "habitat": ["wetland", "field"],
        "primary_color": ["white", "black"],
        "beak_shape": ["flat"],
    },
    "Лебедевые": {
        "size": ["goose"],
        "habitat": ["water"],
        "primary_color": ["white"],
    },
    "Куличковые": {
        "size": ["sparrow"],
        "habitat": ["wetland", "water"],
        "primary_color": ["brown", "gray"],
    },
    "Бекасовые": {
        "size": ["sparrow"],
        "habitat": ["wetland", "water"],
        "primary_color": ["brown"],
    },
    "Трясогузковые": {
        "size": ["tiny"],
        "habitat": ["wetland", "water"],
        "primary_color": ["yellow"],
    },
}

GENUS_PATCHES: dict[str, dict[str, list[str]]] = {
    "Parus": {"primary_color": ["yellow", "green"]},
    "Cyanistes": {"primary_color": ["blue", "yellow"]},
    "Poecile": {"primary_color": ["black", "white"]},
    "Corvus": {"size": ["crow"], "primary_color": ["black"]},
    "Pica": {"primary_color": ["black", "white"], "habitat": ["forest", "field", "urban"]},
    "Turdus": {"size": ["thrush"]},
    "Erithacus": {"size": ["tiny"], "primary_color": ["orange", "brown"]},
    "Regulus": {"size": ["tiny"]},
    "Troglodytes": {"size": ["tiny"]},
    "Aegithalos": {"size": ["tiny"]},
    "Picoides": {"primary_color": ["black", "white"]},
    "Dendrocopos": {"primary_color": ["black", "white", "red"]},
    "Cygnus": {"size": ["goose"], "primary_color": ["white"]},
    "Anser": {"size": ["goose"]},
    "Branta": {"size": ["goose"], "primary_color": ["black", "white"]},
    "Buteo": {"size": ["eagle"]},
    "Aquila": {"size": ["eagle"]},
    "Accipiter": {"size": ["crow"]},
    "Falco": {"size": ["crow"], "primary_color": ["gray"]},
    "Strix": {"primary_color": ["brown"]},
    "Asio": {"primary_color": ["brown"]},
    "Otus": {"size": ["sparrow"]},
    "Ciconia": {"primary_color": ["white", "black"]},
    "Grus": {"size": ["goose"], "primary_color": ["gray"]},
    "Ardea": {"primary_color": ["gray"]},
    "Egretta": {"primary_color": ["white"]},
    "Phalacrocorax": {"primary_color": ["black"]},
    "Larus": {"primary_color": ["white", "gray"]},
    "Chroicocephalus": {"primary_color": ["white", "gray"]},
    "Fringilla": {"primary_color": ["green", "gray"]},
    "Carduelis": {"primary_color": ["yellow", "red"]},
    "Acanthis": {"primary_color": ["red"]},
    "Emberiza": {"habitat": ["field", "forest"]},
    "Motacilla": {"habitat": ["wetland", "field"], "primary_color": ["yellow", "gray"]},
    "Alauda": {"habitat": ["field"]},
    "Garrulus": {"primary_color": ["blue", "brown"]},
    "Nucifraga": {"primary_color": ["black", "white"]},
    "Loxia": {"beak_shape": ["crossbill"]},
}

RU_COLOR_PATTERNS: list[tuple[re.Pattern[str], list[str]]] = [
    (re.compile(r"черн", re.I), ["black"]),
    (re.compile(r"ворон|вороб", re.I), ["black"]),
    (re.compile(r"бел", re.I), ["white"]),
    (re.compile(r"лебед", re.I), ["white"]),
    (re.compile(r"сер|сиз", re.I), ["gray"]),
    (re.compile(r"красн|алый|чир", re.I), ["red"]),
    (re.compile(r"син|лазур", re.I), ["blue"]),
    (re.compile(r"жёлт|жelt|желт", re.I), ["yellow"]),
    (re.compile(r"зелен", re.I), ["green"]),
    (re.compile(r"оранж|рыж", re.I), ["orange"]),
    (re.compile(r"сорок|сквор", re.I), ["black", "white"]),
    (re.compile(r"сойк", re.I), ["blue", "white"]),
]

FALLBACK = {
    "size": ["sparrow"],
    "habitat": ["field"],
    "primary_color": ["brown"],
    "beak_shape": ["medium"],
}


def merge_traits(base: dict[str, list[str]], patch: dict[str, list[str]]) -> dict[str, list[str]]:
    merged = {key: list(values) for key, values in base.items()}
    for key, values in patch.items():
        merged[key] = list(dict.fromkeys(values))
    return merged


def genus_of(scientific_name: str) -> str:
    return scientific_name.split()[0] if scientific_name else ""


def colors_from_ru_name(common_name_ru: str) -> list[str]:
    for pattern, colors in RU_COLOR_PATTERNS:
        if pattern.search(common_name_ru):
            return colors
    return []


def infer_traits(species: dict, overrides: dict[str, dict[str, list[str]]]) -> dict[str, list[str]]:
    order = species.get("order_name") or ""
    family = species.get("family_ru") or ""
    scientific = species.get("scientific_name") or ""
    species_id = species["id"]
    genus = genus_of(scientific)

    traits = dict(FALLBACK)
    if order in ORDER_DEFAULTS:
        traits = merge_traits(traits, ORDER_DEFAULTS[order])
    if family in FAMILY_PATCHES:
        traits = merge_traits(traits, FAMILY_PATCHES[family])
    if genus in GENUS_PATCHES:
        traits = merge_traits(traits, GENUS_PATCHES[genus])

    name_colors = colors_from_ru_name(species.get("common_name_ru", ""))
    if name_colors:
        traits = merge_traits(traits, {"primary_color": name_colors})

    override = overrides.get(species_id) or overrides.get(scientific)
    if override:
        traits = merge_traits(traits, override)

    for key in REQUIRED_TRAIT_KEYS:
        if key not in traits or not traits[key]:
            traits[key] = list(FALLBACK[key])

    return traits


def has_mvp_traits(traits: dict[str, list[str]]) -> bool:
    return all(traits.get(key) for key in REQUIRED_TRAIT_KEYS)


def validate_document(document: dict, species_ids: set[str]) -> None:
    required_root = {"format_version", "catalog_version", "species_count", "species_traits"}
    missing = required_root - set(document)
    if missing:
        raise SystemExit(f"Traits catalog missing keys: {sorted(missing)}")

    entries = document["species_traits"]
    if document["species_count"] != len(entries):
        raise SystemExit(
            f"species_count={document['species_count']} != entries={len(entries)}",
        )

    seen: set[str] = set()
    for index, item in enumerate(entries):
        if "species_id" not in item or "traits" not in item:
            raise SystemExit(f"species_traits[{index}] missing species_id or traits")
        sid = item["species_id"]
        if sid not in species_ids:
            raise SystemExit(f"Unknown species_id in traits: {sid}")
        if sid in seen:
            raise SystemExit(f"Duplicate species_id in traits: {sid}")
        seen.add(sid)
        traits = item["traits"]
        for key in REQUIRED_TRAIT_KEYS:
            if key not in traits or not traits[key]:
                raise SystemExit(f"{sid} missing required trait {key}")


def load_overrides(path: Path) -> dict[str, dict[str, list[str]]]:
    if not path.is_file():
        return {}
    with path.open(encoding="utf-8") as handle:
        raw = json.load(handle)
    return {str(k): {tk: list(tv) for tk, tv in v.items()} for k, v in raw.items()}


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--species",
        type=Path,
        default=DEFAULT_SPECIES,
        help="Input species_ru_v1.json",
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=DEFAULT_OUTPUT,
        help="Output traits_ru_v1.json",
    )
    parser.add_argument(
        "--overrides",
        type=Path,
        default=OVERRIDES_PATH,
        help="Per-species trait overrides (species id or scientific name -> traits)",
    )
    args = parser.parse_args()

    if not args.species.is_file():
        raise SystemExit(f"Species catalog not found: {args.species}")

    catalog = json.loads(args.species.read_text(encoding="utf-8"))
    species_list = catalog["species"]
    species_ids = {item["id"] for item in species_list}
    overrides = load_overrides(args.overrides)

    entries: list[dict] = []
    mvp_count = 0
    for species in species_list:
        traits = infer_traits(species, overrides)
        if has_mvp_traits(traits):
            mvp_count += 1
        entries.append({"species_id": species["id"], "traits": traits})

    entries.sort(key=lambda item: item["species_id"])

    ratio = mvp_count / len(species_list) if species_list else 0.0
    if ratio < MVP_COVERAGE_RATIO:
        raise SystemExit(
            f"MVP trait coverage {ratio:.1%} < {MVP_COVERAGE_RATIO:.0%} "
            f"({mvp_count}/{len(species_list)})",
        )

    document = {
        "format_version": 1,
        "catalog_version": catalog.get("catalog_version", "ru_v1"),
        "species_count": len(entries),
        "mvp_trait_coverage": round(ratio, 4),
        "species_traits": entries,
    }
    validate_document(document, species_ids)

    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open("w", encoding="utf-8") as handle:
        json.dump(document, handle, ensure_ascii=False, indent=2)
        handle.write("\n")

    print(
        f"Wrote {len(entries)} trait records -> {args.output} "
        f"(MVP coverage {ratio:.1%})",
    )


if __name__ == "__main__":
    main()
