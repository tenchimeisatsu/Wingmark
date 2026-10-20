#!/usr/bin/env python3
"""Build Wingmark species_ru_v1.json from eBird taxonomy + RU checklist sources."""

from __future__ import annotations

import argparse
import csv
import json
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from dataclasses import dataclass
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
DATA_DIR = SCRIPT_DIR / "data"
DEFAULT_TAXONOMY_CACHE = DATA_DIR / "cache_ebird_taxonomy.csv"
DEFAULT_TAXONOMY_RU_CACHE = DATA_DIR / "cache_ebird_taxonomy_ru.csv"
FAMILY_RU_PATH = DATA_DIR / "family_ru_by_sci.json"
WIKI_ALIASES_PATH = DATA_DIR / "wiki_en_name_aliases.json"
COMMON_NAME_RU_OVERRIDES_PATH = DATA_DIR / "common_name_ru_overrides.json"
WIKI_PAGE_EN = "List_of_birds_of_Russia"
WIKI_PAGE_RU = "Список_птиц_России"
WIKI_API = "https://en.wikipedia.org/w/api.php"
WIKI_API_RU = "https://ru.wikipedia.org/w/api.php"
CYRILLIC = re.compile(r"[\u0400-\u04FF]")
RU_WIKI_NAME = re.compile(
    r"\*\*?\s*''\[\[([^\]|]+)(?:\|[^\]]+)?\]\]''\s*[—–-]\s*\[\[([^\]|#]+)",
)
EBIRD_TAXONOMY_URL = "https://api.ebird.org/v2/ref/taxonomy/ebird?fmt=csv&cat=species"
EBIRD_SPLIST_URL = "https://api.ebird.org/v2/product/spplist/{region}?fmt=json"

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


def download(url: str, dest: Path) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    print(f"Downloading {url} -> {dest}")
    try:
        urllib.request.urlretrieve(url, dest)
    except urllib.error.URLError as exc:
        raise SystemExit(f"Download failed: {exc}") from exc


def load_taxonomy_csv(path: Path) -> list[dict[str, str]]:
    with path.open(newline="", encoding="utf-8") as handle:
        return list(csv.DictReader(handle))


def fetch_wikipedia_wikitext(page: str, *, api_base: str = WIKI_API) -> str:
    query = (
        f"{api_base}?action=parse&page={urllib.parse.quote(page)}"
        "&prop=wikitext&format=json"
    )
    request = urllib.request.Request(
        query,
        headers={"User-Agent": "WingmarkCatalogBuilder/1.0 (dev; contact: local)"},
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        payload = json.load(response)
    return payload["parse"]["wikitext"]["*"]


def parse_russian_wikipedia_names(wikitext: str) -> dict[str, str]:
    names: dict[str, str] = {}
    for line in wikitext.splitlines():
        match = RU_WIKI_NAME.search(line)
        if not match:
            continue
        scientific = match.group(1).strip().lower()
        names[scientific] = match.group(2).strip()
    return names


def pick_russian_common_name(
    scientific: str,
    ebird_ru: str | None,
    ebird_en: str,
    wiki_ru_names: dict[str, str],
    overrides: dict[str, str],
) -> str:
    for candidate in (
        overrides.get(scientific),
        ebird_ru,
        wiki_ru_names.get(scientific.lower()),
    ):
        if candidate and CYRILLIC.search(candidate):
            return candidate
    return ebird_en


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


def resolve_taxon(
    entry: WikiEntry,
    by_sci: dict[str, dict[str, str]],
    by_common: dict[str, list[dict[str, str]]],
    wiki_aliases: dict[str, str],
) -> dict[str, str] | None:
    row = by_sci.get(entry.scientific_name.lower())
    if row:
        return row

    for candidate in (
        wiki_aliases.get(normalize_name(entry.english_name)),
        entry.english_name,
    ):
        if not candidate:
            continue
        key = normalize_name(candidate)
        alias_target = wiki_aliases.get(key)
        if alias_target:
            key = normalize_name(alias_target)
        matches = by_common.get(key, [])
        if len(matches) == 1:
            return matches[0]
    return None


def fetch_ebird_region_codes(region: str, token: str) -> list[str]:
    request = urllib.request.Request(
        EBIRD_SPLIST_URL.format(region=region),
        headers={"X-eBirdApiToken": token},
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        payload = json.load(response)
    if not isinstance(payload, list):
        raise SystemExit(f"Unexpected spplist response: {payload!r}")
    return [str(code) for code in payload]


def build_species_records(
    wiki_entries: list[WikiEntry],
    taxonomy_en: list[dict[str, str]],
    taxonomy_ru: dict[str, dict[str, str]],
    family_ru: dict[str, str],
    wiki_aliases: dict[str, str],
    wiki_ru_names: dict[str, str],
    common_name_overrides: dict[str, str],
    *,
    allowed_codes: set[str] | None,
) -> tuple[list[dict], list[str]]:
    by_sci = {row["SCIENTIFIC_NAME"].lower(): row for row in taxonomy_en}
    by_common: dict[str, list[dict[str, str]]] = {}
    for row in taxonomy_en:
        by_common.setdefault(normalize_name(row["COMMON_NAME"]), []).append(row)

    species: list[dict] = []
    seen_codes: set[str] = set()
    warnings: list[str] = []

    for entry in wiki_entries:
        row = resolve_taxon(entry, by_sci, by_common, wiki_aliases)
        if row is None:
            warnings.append(
                f"No taxonomy match: {entry.english_name} / {entry.scientific_name}",
            )
            continue

        code = row["SPECIES_CODE"]
        if allowed_codes is not None and code not in allowed_codes:
            continue
        if code in seen_codes:
            continue
        seen_codes.add(code)

        ru_row = taxonomy_ru.get(code, row)
        family_sci = row["FAMILY_SCI_NAME"]
        family_ru_name = family_ru.get(family_sci)
        if not family_ru_name:
            family_ru_name = row["FAMILY_COM_NAME"]
            warnings.append(f"Missing family_ru for {family_sci}, using English label")

        scientific = row["SCIENTIFIC_NAME"]
        common_ru = pick_russian_common_name(
            scientific,
            ru_row.get("COMMON_NAME"),
            row["COMMON_NAME"],
            wiki_ru_names,
            common_name_overrides,
        )
        if not CYRILLIC.search(common_ru):
            warnings.append(
                f"No Cyrillic common name: {scientific} ({common_ru})",
            )
        description = (
            f"{common_ru} ({scientific}) — вид из орнитологического checklist России, "
            "доступен offline в справочнике Wingmark."
        )

        species.append(
            {
                "id": code,
                "scientific_name": scientific,
                "common_name_ru": common_ru,
                "ebird_code": code,
                "family_ru": family_ru_name,
                "order_name": row["ORDER"],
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
            "ebird_code",
            "family_ru",
            "order_name",
            "breeding_status",
            "description_short",
        ):
            if key not in item:
                raise SystemExit(f"species[{index}] missing {key}")
        if item["id"] != item["ebird_code"]:
            raise SystemExit(f"species[{index}] id != ebird_code")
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
        "--source",
        choices=("wikipedia", "ebird-codes"),
        default="wikipedia",
        help="Checklist source (default: Wikipedia List of birds of Russia)",
    )
    parser.add_argument(
        "--codes-file",
        type=Path,
        help="One eBird species code per line (with --source ebird-codes)",
    )
    parser.add_argument(
        "--fetch-ebird-region",
        metavar="REGION",
        help="Use eBird spplist for region (requires EBIRD_API_TOKEN)",
    )
    parser.add_argument(
        "--skip-download",
        action="store_true",
        help="Use cached taxonomy CSV in tools/catalog-builder/data/",
    )
    parser.add_argument(
        "--catalog-version",
        default="ru_v1",
        help="Value for catalog_version field",
    )
    args = parser.parse_args()

    if not args.skip_download:
        download(EBIRD_TAXONOMY_URL, DEFAULT_TAXONOMY_CACHE)
        download(
            EBIRD_TAXONOMY_URL + "&locale=ru",
            DEFAULT_TAXONOMY_RU_CACHE,
        )

    if not DEFAULT_TAXONOMY_CACHE.is_file() or not DEFAULT_TAXONOMY_RU_CACHE.is_file():
        raise SystemExit(
            "Taxonomy cache missing. Run without --skip-download or place CSV files in data/.",
        )

    taxonomy_en = load_taxonomy_csv(DEFAULT_TAXONOMY_CACHE)
    taxonomy_ru = {
        row["SPECIES_CODE"]: row for row in load_taxonomy_csv(DEFAULT_TAXONOMY_RU_CACHE)
    }
    family_ru = json.loads(FAMILY_RU_PATH.read_text(encoding="utf-8"))
    wiki_aliases = load_json_map(WIKI_ALIASES_PATH)
    common_name_overrides = json.loads(
        COMMON_NAME_RU_OVERRIDES_PATH.read_text(encoding="utf-8"),
    )

    allowed_codes: set[str] | None = None
    if args.fetch_ebird_region:
        token = __import__("os").environ.get("EBIRD_API_TOKEN", "").strip()
        if not token:
            raise SystemExit("--fetch-ebird-region requires EBIRD_API_TOKEN")
        allowed_codes = set(fetch_ebird_region_codes(args.fetch_ebird_region, token))
        print(f"eBird region {args.fetch_ebird_region}: {len(allowed_codes)} codes")

    wiki_ru_names = parse_russian_wikipedia_names(
        fetch_wikipedia_wikitext(WIKI_PAGE_RU, api_base=WIKI_API_RU),
    )

    if args.source == "wikipedia":
        wikitext = fetch_wikipedia_wikitext(WIKI_PAGE_EN)
        wiki_entries = parse_wikipedia_checklist(wikitext)
    else:
        codes_path = args.codes_file
        if codes_path is None or not codes_path.is_file():
            raise SystemExit("--codes-file required for --source ebird-codes")
        codes = [
            line.strip()
            for line in codes_path.read_text(encoding="utf-8").splitlines()
            if line.strip() and not line.startswith("#")
        ]
        by_code = {row["SPECIES_CODE"]: row for row in taxonomy_en}
        wiki_entries = []
        for code in codes:
            row = by_code.get(code)
            if not row:
                print(f"Warning: unknown eBird code {code}", file=sys.stderr)
                continue
            wiki_entries.append(
                WikiEntry(
                    english_name=row["COMMON_NAME"],
                    scientific_name=row["SCIENTIFIC_NAME"],
                    breeding_status="nesting",
                ),
            )

    species, warnings = build_species_records(
        wiki_entries,
        taxonomy_en,
        taxonomy_ru,
        family_ru,
        wiki_aliases,
        wiki_ru_names,
        common_name_overrides,
        allowed_codes=allowed_codes,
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
