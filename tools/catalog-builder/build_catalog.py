#!/usr/bin/env python3
"""Build Wingmark species_ru_v1.json from Wikipedia checklists and Wikidata."""

from __future__ import annotations

import argparse
import json
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from dataclasses import dataclass
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
DATA_DIR = SCRIPT_DIR / "data"
FAMILY_RU_PATH = DATA_DIR / "family_ru_by_sci.json"
WIKI_ALIASES_PATH = DATA_DIR / "wiki_en_name_aliases.json"
COMMON_NAME_RU_OVERRIDES_PATH = DATA_DIR / "common_name_ru_overrides.json"
WIKIDATA_CACHE_PATH = DATA_DIR / ".cache_wikidata_taxa.json"
LEGACY_IDS_PATH = DATA_DIR / "legacy_species_ids.json"
WIKI_PAGE_EN = "List_of_birds_of_Russia"
WIKI_PAGE_RU = "Список_птиц_России"
WIKI_API = "https://en.wikipedia.org/w/api.php"
WIKI_API_RU = "https://ru.wikipedia.org/w/api.php"
WIKIDATA_SPARQL = "https://query.wikidata.org/sparql"
USER_AGENT = "WingmarkCatalogBuilder/1.0 (https://github.com/tenchimeisatsu/Wingmark)"
CYRILLIC = re.compile(r"[\u0400-\u04FF]")
RU_WIKI_NAME = re.compile(
    r"\*\*?\s*''\[\[([^\]|]+)(?:\|[^\]]+)?\]\]''\s*[—–-]\s*\[\[([^\]|#]+)",
)
RU_BT_LATRUS = re.compile(
    r"\{\{bt-latrus\|([^}|]+)\|([^}|]+)",
    re.IGNORECASE,
)

DEFAULT_OUTPUT = (
    SCRIPT_DIR.parent.parent
    / "app"
    / "src"
    / "main"
    / "assets"
    / "catalog"
    / "species_ru_v1.json"
)


@dataclass
class WikiEntry:
    english_name: str
    scientific_name: str
    breeding_status: str


def fetch_json(url: str, *, data: bytes | None = None, headers: dict[str, str] | None = None) -> dict:
    request_headers = {"User-Agent": USER_AGENT}
    if headers:
        request_headers.update(headers)
    request = urllib.request.Request(url, data=data, headers=request_headers)
    try:
        with urllib.request.urlopen(request, timeout=90) as response:
            return json.load(response)
    except urllib.error.URLError as exc:
        raise SystemExit(f"Download failed: {url}: {exc}") from exc


def fetch_wikipedia_wikitext(page: str, *, api_base: str = WIKI_API) -> str:
    query = (
        f"{api_base}?action=parse&page={urllib.parse.quote(page)}"
        "&prop=wikitext&format=json"
    )
    payload = fetch_json(query)
    return payload["parse"]["wikitext"]["*"]


def parse_russian_wikipedia_names(wikitext: str) -> dict[str, str]:
    names: dict[str, str] = {}
    for line in wikitext.splitlines():
        match = RU_BT_LATRUS.search(line) or RU_WIKI_NAME.search(line)
        if not match:
            continue
        scientific = match.group(1).strip().lower()
        russian = match.group(2).strip()
        if scientific and russian:
            names[scientific] = russian
    return names


def pick_russian_common_name(
    scientific: str,
    wikidata_ru: str | None,
    english_name: str,
    wiki_ru_names: dict[str, str],
    overrides: dict[str, str],
) -> str:
    for candidate in (
        overrides.get(scientific),
        wiki_ru_names.get(scientific.lower()),
        wikidata_ru,
    ):
        if candidate and CYRILLIC.search(candidate):
            return candidate[:1].upper() + candidate[1:]
    return english_name


def parse_wikipedia_checklist(wikitext: str) -> list[WikiEntry]:
    entries: list[WikiEntry] = []
    for line in wikitext.splitlines():
        if not line.strip().startswith("*"):
            continue
        match = re.search(
            r"\*\[\[([^\]|#]+)(?:\|([^\]]+))?\]\], ''([^']+)''",
            line,
        )
        if not match:
            continue
        english = (match.group(2) or match.group(1)).strip()
        scientific = match.group(3).strip()
        status = "nesting"
        if "(A)" in line:
            status = "vagrant"
        elif re.search(r"\(Ex\)|\(Ext\)", line):
            status = "extinct_local"
        entries.append(
            WikiEntry(
                english_name=english,
                scientific_name=scientific,
                breeding_status=status,
            ),
        )
    return entries


def normalize_name(value: str) -> str:
    return re.sub(r"\s+", " ", value.strip().lower())


def load_json_map(path: Path) -> dict[str, str]:
    if not path.is_file():
        return {}
    with path.open(encoding="utf-8") as handle:
        raw = json.load(handle)
    return {normalize_name(k): v for k, v in raw.items()}


def sparql_escape(value: str) -> str:
    return value.replace("\\", "\\\\").replace('"', '\\"')


def fetch_wikidata_batch(scientific_names: list[str]) -> dict[str, dict[str, str]]:
    values = " ".join(f'"{sparql_escape(name)}"' for name in scientific_names)
    query = f"""
    SELECT ?sci ?item ?ruLabel ?enLabel ?familySci ?orderSci WHERE {{
      VALUES ?sci {{ {values} }}
      ?item wdt:P225 ?sci.
      OPTIONAL {{ ?item rdfs:label ?ruLabel. FILTER(LANG(?ruLabel) = "ru") }}
      OPTIONAL {{ ?item rdfs:label ?enLabel. FILTER(LANG(?enLabel) = "en") }}
      OPTIONAL {{
        ?item wdt:P171+ ?family.
        ?family wdt:P105 wd:Q35409.
        ?family wdt:P225 ?familySci.
      }}
      OPTIONAL {{
        ?item wdt:P171+ ?order.
        ?order wdt:P105 wd:Q36602.
        ?order wdt:P225 ?orderSci.
      }}
    }}
    """
    body = urllib.parse.urlencode({"query": query, "format": "json"}).encode("utf-8")
    payload = fetch_json(
        WIKIDATA_SPARQL,
        data=body,
        headers={
            "Accept": "application/sparql-results+json",
            "Content-Type": "application/x-www-form-urlencoded",
        },
    )
    found: dict[str, dict[str, str]] = {}
    for row in payload.get("results", {}).get("bindings", []):
        scientific = row.get("sci", {}).get("value", "").strip()
        item = row.get("item", {}).get("value", "").rsplit("/", 1)[-1]
        if not scientific or not item.startswith("Q"):
            continue
        current = found.get(scientific.lower(), {})
        found[scientific.lower()] = {
            "wikidata_id": current.get("wikidata_id") or item,
            "ru_label": current.get("ru_label") or row.get("ruLabel", {}).get("value", ""),
            "en_label": current.get("en_label") or row.get("enLabel", {}).get("value", ""),
            "family_sci": current.get("family_sci") or row.get("familySci", {}).get("value", ""),
            "order_name": current.get("order_name") or row.get("orderSci", {}).get("value", ""),
        }
    return found


def load_wikidata_taxa(scientific_names: list[str], *, skip_download: bool) -> dict[str, dict[str, str]]:
    cache: dict[str, dict[str, str]] = {}
    if WIKIDATA_CACHE_PATH.is_file():
        cache = json.loads(WIKIDATA_CACHE_PATH.read_text(encoding="utf-8"))
    missing = [name for name in scientific_names if name.lower() not in cache]
    if skip_download:
        return cache
    batch_size = 40
    for start in range(0, len(missing), batch_size):
        batch = missing[start : start + batch_size]
        print(f"Wikidata batch {start + 1}-{start + len(batch)} / {len(missing)}")
        cache.update(fetch_wikidata_batch(batch))
        WIKIDATA_CACHE_PATH.write_text(
            json.dumps(cache, ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8",
        )
        time.sleep(1)
    return cache


def slug_id(scientific_name: str) -> str:
    slug = re.sub(r"[^a-z0-9]+", "_", scientific_name.strip().lower()).strip("_")
    return slug or "unknown_species"


def build_species_records(
    wiki_entries: list[WikiEntry],
    wikidata: dict[str, dict[str, str]],
    family_ru: dict[str, str],
    wiki_aliases: dict[str, str],
    wiki_ru_names: dict[str, str],
    common_name_overrides: dict[str, str],
    legacy_ids: dict[str, str],
) -> tuple[list[dict], list[str]]:
    species: list[dict] = []
    seen_ids: set[str] = set()
    warnings: list[str] = []

    for entry in wiki_entries:
        scientific = entry.scientific_name
        taxon = wikidata.get(scientific.lower())
        if taxon is None:
            alias = wiki_aliases.get(normalize_name(entry.english_name))
            if alias:
                taxon = wikidata.get(alias.lower())
                if taxon:
                    scientific = alias
        if taxon is None:
            warnings.append(
                f"No Wikidata match: {entry.english_name} / {entry.scientific_name}",
            )
            taxon = {}

        # Keep the 1.0.0 species.id so existing sightings stay attached to a species.
        species_id = (
            legacy_ids.get(entry.scientific_name.lower())
            or taxon.get("wikidata_id")
            or slug_id(entry.scientific_name)
        )
        if species_id in seen_ids:
            continue
        seen_ids.add(species_id)

        family_sci = taxon.get("family_sci", "")
        family_ru_name = family_ru.get(family_sci)
        if not family_ru_name:
            family_ru_name = family_sci or "Птицы"
            if family_sci:
                warnings.append(f"Missing family_ru for {family_sci}, using scientific family")

        common_ru = pick_russian_common_name(
            entry.scientific_name,
            taxon.get("ru_label"),
            taxon.get("en_label") or entry.english_name,
            wiki_ru_names,
            common_name_overrides,
        )
        if not CYRILLIC.search(common_ru):
            warnings.append(
                f"No Cyrillic common name: {entry.scientific_name} ({common_ru})",
            )
        description = (
            f"{common_ru} ({entry.scientific_name}) — {family_ru_name}. "
            "Краткое описание собрано из справочника Wingmark."
        )

        species.append(
            {
                "id": species_id,
                "scientific_name": entry.scientific_name,
                "common_name_ru": common_ru,
                "wikidata_id": taxon.get("wikidata_id") or "",
                "ebird_code": species_id,
                "family_ru": family_ru_name,
                "order_name": taxon.get("order_name") or "",
                "breeding_status": entry.breeding_status,
                "description_short": description,
                "thumbnail_asset": None,
            },
        )

    species.sort(key=lambda item: item["common_name_ru"].casefold())
    return species, warnings


def validate_catalog(document: dict) -> None:
    required_root = {"format_version", "catalog_version", "species_count", "species"}
    missing = required_root - set(document)
    if missing:
        raise SystemExit(f"Catalog missing keys: {sorted(missing)}")

    species = document["species"]
    if document["species_count"] != len(species):
        raise SystemExit(
            f"species_count={document['species_count']} != len(species)={len(species)}",
        )

    ids: set[str] = set()
    for index, item in enumerate(species):
        for key in (
            "id",
            "scientific_name",
            "common_name_ru",
            "wikidata_id",
            "ebird_code",
            "family_ru",
            "order_name",
            "breeding_status",
            "description_short",
        ):
            if key not in item:
                raise SystemExit(f"species[{index}] missing {key}")
        if item["id"] != item["ebird_code"]:
            raise SystemExit(f"species[{index}] id != stable catalog code")
        if item["id"] in ids:
            raise SystemExit(f"Duplicate species id: {item['id']}")
        ids.add(item["id"])


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--output",
        type=Path,
        default=DEFAULT_OUTPUT,
        help="Path to species_ru_v1.json",
    )
    parser.add_argument(
        "--skip-download",
        action="store_true",
        help="Use cached Wikidata taxa in tools/catalog-builder/data/",
    )
    parser.add_argument(
        "--catalog-version",
        default="ru_v2",
        help="Value for catalog_version field",
    )
    args = parser.parse_args()

    family_ru = json.loads(FAMILY_RU_PATH.read_text(encoding="utf-8"))
    wiki_aliases = load_json_map(WIKI_ALIASES_PATH)
    common_name_overrides = json.loads(
        COMMON_NAME_RU_OVERRIDES_PATH.read_text(encoding="utf-8"),
    )

    wiki_ru_names = parse_russian_wikipedia_names(
        fetch_wikipedia_wikitext(WIKI_PAGE_RU, api_base=WIKI_API_RU),
    )
    wiki_entries = parse_wikipedia_checklist(fetch_wikipedia_wikitext(WIKI_PAGE_EN))
    scientific_names = sorted({entry.scientific_name for entry in wiki_entries})
    wikidata = load_wikidata_taxa(scientific_names, skip_download=args.skip_download)
    legacy_ids = {}
    if LEGACY_IDS_PATH.is_file():
        raw_legacy = json.loads(LEGACY_IDS_PATH.read_text(encoding="utf-8"))
        legacy_ids = {str(key).strip().lower(): str(value) for key, value in raw_legacy.items()}

    species, warnings = build_species_records(
        wiki_entries,
        wikidata,
        family_ru,
        wiki_aliases,
        wiki_ru_names,
        common_name_overrides,
        legacy_ids,
    )

    for message in warnings:
        print(f"Warning: {message}", file=sys.stderr)

    document = {
        "format_version": 1,
        "catalog_version": args.catalog_version,
        "species_count": len(species),
        "species": species,
    }
    validate_catalog(document)

    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open("w", encoding="utf-8") as handle:
        json.dump(document, handle, ensure_ascii=False, indent=2)
        handle.write("\n")

    print(f"Wrote {len(species)} species -> {args.output}")


if __name__ == "__main__":
    main()
