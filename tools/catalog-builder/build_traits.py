#!/usr/bin/env python3
"""Build traits_ru_v1.json from species_ru_v1.json (order/family/genus heuristics + overrides)."""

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
UNION_KEYS = ("habitat", "season_hint", "primary_color")

# --- Heuristic maps (order / family_ru / genus) ---

ORDER_DEFAULTS: dict[str, dict[str, list[str]]] = {
    "Passeriformes": {
        "size": ["sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Charadriiformes": {
        "size": ["crow", "sparrow"],
        "habitat": ["wetland", "water", "field"],
        "primary_color": ["gray", "brown"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Anseriformes": {
        "size": ["goose"],
        "habitat": ["water", "wetland"],
        "primary_color": ["brown"],
        "beak_shape": ["flat"],
        "leg_color": ["yellow"],
    },
    "Accipitriformes": {
        "size": ["eagle", "crow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["hooked"],
        "leg_color": ["yellow"],
    },
    "Falconiformes": {
        "size": ["crow"],
        "habitat": ["field", "forest"],
        "primary_color": ["gray", "brown"],
        "beak_shape": ["hooked"],
        "leg_color": ["yellow"],
    },
    "Strigiformes": {
        "size": ["crow"],
        "habitat": ["forest"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["hooked"],
        "leg_color": ["yellow"],
    },
    "Piciformes": {
        "size": ["sparrow", "thrush"],
        "habitat": ["forest"],
        "primary_color": ["black", "white"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Columbiformes": {
        "size": ["thrush", "sparrow"],
        "habitat": ["forest", "urban", "field"],
        "primary_color": ["gray"],
        "beak_shape": ["medium"],
        "leg_color": ["pink"],
    },
    "Galliformes": {
        "size": ["crow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Gruiformes": {
        "size": ["crow"],
        "habitat": ["wetland", "field", "water"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Pelecaniformes": {
        "size": ["goose", "eagle"],
        "habitat": ["water", "wetland"],
        "primary_color": ["gray", "white"],
        "beak_shape": ["long"],
        "leg_color": ["dark"],
    },
    "Suliformes": {
        "size": ["goose"],
        "habitat": ["water", "coast"],
        "primary_color": ["black"],
        "beak_shape": ["hooked"],
        "leg_color": ["dark"],
    },
    "Procellariiformes": {
        "size": ["goose", "crow"],
        "habitat": ["water", "coast"],
        "primary_color": ["gray", "white"],
        "beak_shape": ["hooked"],
        "leg_color": ["pink"],
    },
    "Coraciiformes": {
        "size": ["sparrow", "thrush"],
        "habitat": ["forest", "water", "field"],
        "primary_color": ["blue", "orange"],
        "beak_shape": ["long"],
        "leg_color": ["pink"],
    },
    "Cuculiformes": {
        "size": ["crow", "thrush"],
        "habitat": ["forest", "field"],
        "primary_color": ["gray"],
        "beak_shape": ["medium"],
        "leg_color": ["yellow"],
    },
    "Caprimulgiformes": {
        "size": ["thrush", "sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["gray", "brown"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Apodiformes": {
        "size": ["sparrow"],
        "habitat": ["urban", "forest", "field"],
        "primary_color": ["black"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Ciconiiformes": {
        "size": ["eagle", "goose"],
        "habitat": ["wetland", "field"],
        "primary_color": ["white", "black"],
        "beak_shape": ["long"],
        "leg_color": ["pink"],
    },
    "Gaviiformes": {
        "size": ["goose"],
        "habitat": ["water", "coast"],
        "primary_color": ["black", "white", "gray"],
        "beak_shape": ["long"],
        "leg_color": ["dark"],
    },
    "Podicipediformes": {
        "size": ["crow", "goose"],
        "habitat": ["water", "wetland"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Otidiformes": {
        "size": ["eagle", "goose"],
        "habitat": ["field"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["yellow"],
    },
    "Pterocliformes": {
        "size": ["thrush", "crow"],
        "habitat": ["field"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Phoenicopteriformes": {
        "size": ["eagle"],
        "habitat": ["water", "wetland"],
        "primary_color": ["pink", "white"],
        "beak_shape": ["flat"],
        "leg_color": ["pink"],
    },
    "Bucerotiformes": {
        "size": ["thrush"],
        "habitat": ["field", "forest"],
        "primary_color": ["orange", "black", "white"],
        "beak_shape": ["long"],
        "leg_color": ["dark"],
    },
}

FAMILY_PATCHES: dict[str, dict[str, list[str]]] = {
    "Авдотковые": {
        "size": ["crow"],
        "habitat": ["field"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["yellow"],
    },
    "Авосетовые": {
        "size": ["crow", "thrush"],
        "habitat": ["wetland", "water"],
        "primary_color": ["black", "white"],
        "beak_shape": ["long"],
        "leg_color": ["dark"],
    },
    "Аистовые": {
        "size": ["eagle", "goose"],
        "habitat": ["wetland", "field"],
        "primary_color": ["white", "black"],
        "beak_shape": ["long"],
        "leg_color": ["pink"],
    },
    "Альбатросовые": {
        "size": ["eagle", "goose"],
        "habitat": ["water", "coast"],
        "primary_color": ["white", "gray"],
        "beak_shape": ["hooked"],
        "leg_color": ["pink"],
    },
    "Американские воробьи": {
        "size": ["sparrow"],
        "habitat": ["field", "forest"],
        "primary_color": ["brown"],
        "beak_shape": ["thick"],
        "leg_color": ["dark"],
    },
    "Баклановые": {
        "size": ["goose"],
        "habitat": ["water", "coast"],
        "primary_color": ["black"],
        "beak_shape": ["hooked"],
        "leg_color": ["dark"],
    },
    "Бегунковые": {
        "size": ["thrush", "sparrow"],
        "habitat": ["field"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Бекасовые": {
        "size": ["sparrow", "thrush"],
        "habitat": ["wetland", "water"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["long"],
        "leg_color": ["yellow"],
    },
    "Белоглазковые": {
        "size": ["tiny", "sparrow"],
        "habitat": ["forest"],
        "primary_color": ["green", "yellow"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Буревестниковые": {
        "size": ["crow", "goose"],
        "habitat": ["water", "coast"],
        "primary_color": ["gray", "white", "brown"],
        "beak_shape": ["hooked"],
        "leg_color": ["pink"],
    },
    "Бюльбюлевые": {
        "size": ["sparrow"],
        "habitat": ["forest"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Веерохвостковые": {
        "size": ["sparrow"],
        "habitat": ["forest"],
        "primary_color": ["gray", "yellow"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Воробьиные": {
        "size": ["sparrow"],
        "habitat": ["urban", "field", "forest"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["thick"],
        "leg_color": ["dark"],
    },
    "Врановые": {
        "size": ["crow"],
        "habitat": ["forest", "field", "urban"],
        "primary_color": ["black"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Вьюрковые": {
        "size": ["sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown", "yellow"],
        "beak_shape": ["thick"],
        "leg_color": ["dark"],
    },
    "Гагаровые": {
        "size": ["goose"],
        "habitat": ["water", "coast"],
        "primary_color": ["black", "white", "gray"],
        "beak_shape": ["long"],
        "leg_color": ["dark"],
    },
    "Голубиные": {
        "size": ["thrush", "sparrow"],
        "habitat": ["forest", "urban", "field"],
        "primary_color": ["gray"],
        "beak_shape": ["medium"],
        "leg_color": ["pink"],
    },
    "Древесницы": {
        "size": ["sparrow", "tiny"],
        "habitat": ["forest"],
        "primary_color": ["yellow", "green"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Дроздовые": {
        "size": ["thrush"],
        "habitat": ["forest", "urban", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Дронговые": {
        "size": ["thrush", "sparrow"],
        "habitat": ["forest"],
        "primary_color": ["black"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Дрофиные": {
        "size": ["eagle", "goose"],
        "habitat": ["field"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["yellow"],
    },
    "Дятловые": {
        "size": ["sparrow", "thrush"],
        "habitat": ["forest", "urban"],
        "primary_color": ["black", "white"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Жаворонковые": {
        "size": ["sparrow"],
        "habitat": ["field"],
        "primary_color": ["brown"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Журавлиные": {
        "size": ["eagle"],
        "habitat": ["wetland", "field"],
        "primary_color": ["gray"],
        "beak_shape": ["long"],
        "leg_color": ["dark"],
    },
    "Завирушковые": {
        "size": ["sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Зимородковые": {
        "size": ["sparrow"],
        "habitat": ["water", "wetland"],
        "primary_color": ["blue", "orange"],
        "beak_shape": ["long"],
        "leg_color": ["pink"],
    },
    "Ибисовые": {
        "size": ["goose", "crow"],
        "habitat": ["wetland", "water"],
        "primary_color": ["white", "brown"],
        "beak_shape": ["long"],
        "leg_color": ["dark"],
    },
    "Иволговые": {
        "size": ["thrush", "sparrow"],
        "habitat": ["forest"],
        "primary_color": ["yellow", "black"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Кайровые": {
        "size": ["crow", "sparrow"],
        "habitat": ["water", "coast"],
        "primary_color": ["black", "white"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Камышовковые": {
        "size": ["sparrow"],
        "habitat": ["wetland", "forest"],
        "primary_color": ["brown"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Кардиналовые": {
        "size": ["sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["blue"],
        "beak_shape": ["thick"],
        "leg_color": ["dark"],
    },
    "Качурковые": {
        "size": ["sparrow"],
        "habitat": ["water", "coast"],
        "primary_color": ["black", "gray"],
        "beak_shape": ["hooked"],
        "leg_color": ["dark"],
    },
    "Клиноклювые": {
        "size": ["crow"],
        "habitat": ["water", "mountain"],
        "primary_color": ["gray", "brown"],
        "beak_shape": ["long"],
        "leg_color": ["pink"],
    },
    "Козодоевые": {
        "size": ["thrush", "sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["gray", "brown"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Колибри": {
        "size": ["tiny"],
        "habitat": ["forest", "urban"],
        "primary_color": ["green", "orange"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Корольковые": {
        "size": ["tiny"],
        "habitat": ["forest"],
        "primary_color": ["green", "yellow"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Крапивниковые": {
        "size": ["tiny"],
        "habitat": ["forest", "wetland"],
        "primary_color": ["brown"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Крачковые": {
        "size": ["crow", "sparrow"],
        "habitat": ["water", "coast", "wetland"],
        "primary_color": ["white", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["pink"],
    },
    "Кукушковые": {
        "size": ["crow", "thrush"],
        "habitat": ["forest", "field"],
        "primary_color": ["gray"],
        "beak_shape": ["medium"],
        "leg_color": ["yellow"],
    },
    "Кулики-сороки": {
        "size": ["crow"],
        "habitat": ["coast", "water", "wetland"],
        "primary_color": ["black", "white"],
        "beak_shape": ["long"],
        "leg_color": ["pink"],
    },
    "Кустарниковые": {
        "size": ["sparrow"],
        "habitat": ["forest", "wetland"],
        "primary_color": ["brown"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Ласточковые": {
        "size": ["sparrow"],
        "habitat": ["field", "urban", "water"],
        "primary_color": ["black", "white", "brown"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Личинкоедовые": {
        "size": ["sparrow"],
        "habitat": ["forest"],
        "primary_color": ["gray", "white"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Монарховые": {
        "size": ["sparrow"],
        "habitat": ["forest"],
        "primary_color": ["black", "white"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Мухоловковые": {
        "size": ["sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["gray", "brown"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Овсянковые": {
        "size": ["sparrow"],
        "habitat": ["field", "forest"],
        "primary_color": ["brown", "yellow"],
        "beak_shape": ["thick"],
        "leg_color": ["dark"],
    },
    "Олушиные": {
        "size": ["goose"],
        "habitat": ["water", "coast"],
        "primary_color": ["white", "brown"],
        "beak_shape": ["long"],
        "leg_color": ["dark"],
    },
    "Оляпковые": {
        "size": ["sparrow"],
        "habitat": ["water", "mountain"],
        "primary_color": ["brown", "white"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Ополовниковые": {
        "size": ["tiny"],
        "habitat": ["forest"],
        "primary_color": ["white", "black", "pink"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Пастушковые": {
        "size": ["crow", "sparrow"],
        "habitat": ["wetland", "water"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["green"],
    },
    "Пеликановые": {
        "size": ["eagle"],
        "habitat": ["water", "wetland"],
        "primary_color": ["white"],
        "beak_shape": ["flat"],
        "leg_color": ["pink"],
    },
    "Пеночковые": {
        "size": ["tiny", "sparrow"],
        "habitat": ["forest"],
        "primary_color": ["green", "brown", "yellow"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Питтовые": {
        "size": ["sparrow"],
        "habitat": ["forest"],
        "primary_color": ["green", "yellow", "blue"],
        "beak_shape": ["medium"],
        "leg_color": ["pink"],
    },
    "Пищуховые": {
        "size": ["tiny", "sparrow"],
        "habitat": ["forest"],
        "primary_color": ["brown", "white"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Поганковые": {
        "size": ["crow", "goose"],
        "habitat": ["water", "wetland"],
        "primary_color": ["brown", "gray", "black"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Поморниковые": {
        "size": ["crow", "goose"],
        "habitat": ["water", "coast", "tundra"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["hooked"],
        "leg_color": ["dark"],
    },
    "Поползневые": {
        "size": ["sparrow"],
        "habitat": ["forest"],
        "primary_color": ["gray", "white", "brown"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Ремезовые": {
        "size": ["tiny", "sparrow"],
        "habitat": ["wetland", "forest"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Ржанковые": {
        "size": ["thrush", "sparrow"],
        "habitat": ["field", "wetland", "coast"],
        "primary_color": ["brown", "gray", "white"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Рябковые": {
        "size": ["thrush", "crow"],
        "habitat": ["field"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Сверчковые": {
        "size": ["sparrow"],
        "habitat": ["wetland", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Свиристелевые": {
        "size": ["sparrow"],
        "habitat": ["forest", "urban"],
        "primary_color": ["gray", "brown", "yellow"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Сизоворонковые": {
        "size": ["crow", "thrush"],
        "habitat": ["field", "forest"],
        "primary_color": ["blue", "brown"],
        "beak_shape": ["medium"],
        "leg_color": ["yellow"],
    },
    "Синицевые": {
        "size": ["tiny", "sparrow"],
        "habitat": ["forest", "urban"],
        "primary_color": ["yellow", "green", "blue"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Сипуховые": {
        "size": ["crow"],
        "habitat": ["urban", "field", "forest"],
        "primary_color": ["white", "brown"],
        "beak_shape": ["hooked"],
        "leg_color": ["dark"],
    },
    "Скворцовые": {
        "size": ["sparrow", "thrush"],
        "habitat": ["urban", "field", "forest"],
        "primary_color": ["black"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Скопиные": {
        "size": ["eagle"],
        "habitat": ["water", "coast"],
        "primary_color": ["brown", "white"],
        "beak_shape": ["hooked"],
        "leg_color": ["dark"],
    },
    "Славковые": {
        "size": ["sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Совиные": {
        "size": ["crow"],
        "habitat": ["forest"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["hooked"],
        "leg_color": ["yellow"],
    },
    "Соколиные": {
        "size": ["crow"],
        "habitat": ["field", "forest"],
        "primary_color": ["gray", "brown"],
        "beak_shape": ["hooked"],
        "leg_color": ["yellow"],
    },
    "Сорокопутовые": {
        "size": ["sparrow", "thrush"],
        "habitat": ["field", "forest"],
        "primary_color": ["gray", "brown", "black"],
        "beak_shape": ["hooked"],
        "leg_color": ["dark"],
    },
    "Стенолазовые": {
        "size": ["sparrow"],
        "habitat": ["mountain"],
        "primary_color": ["gray", "red"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Стрижиные": {
        "size": ["sparrow"],
        "habitat": ["urban", "forest", "field"],
        "primary_color": ["black"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Суторовые": {
        "size": ["sparrow"],
        "habitat": ["wetland"],
        "primary_color": ["brown"],
        "beak_shape": ["thick"],
        "leg_color": ["dark"],
    },
    "Тетеревиные": {
        "size": ["crow"],
        "habitat": ["forest"],
        "primary_color": ["brown"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Трупиаловые": {
        "size": ["sparrow"],
        "habitat": ["field"],
        "primary_color": ["black", "yellow"],
        "beak_shape": ["thick"],
        "leg_color": ["dark"],
    },
    "Трясогузковые": {
        "size": ["sparrow"],
        "habitat": ["field", "water", "urban"],
        "primary_color": ["gray", "yellow", "white"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Трёхпёрстковые": {
        "size": ["sparrow"],
        "habitat": ["field"],
        "primary_color": ["brown"],
        "beak_shape": ["medium"],
        "leg_color": ["yellow"],
    },
    "Удодовые": {
        "size": ["thrush"],
        "habitat": ["field", "forest"],
        "primary_color": ["orange", "black", "white"],
        "beak_shape": ["long"],
        "leg_color": ["dark"],
    },
    "Усатые": {
        "size": ["sparrow"],
        "habitat": ["wetland"],
        "primary_color": ["brown", "gray"],
        "beak_shape": ["thick"],
        "leg_color": ["dark"],
    },
    "Утиные": {
        "size": ["goose"],
        "habitat": ["water", "wetland"],
        "primary_color": ["brown"],
        "beak_shape": ["flat"],
        "leg_color": ["yellow"],
    },
    "Фазановые": {
        "size": ["crow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Фламинговые": {
        "size": ["eagle"],
        "habitat": ["water", "wetland"],
        "primary_color": ["pink", "white"],
        "beak_shape": ["flat"],
        "leg_color": ["pink"],
    },
    "Фрегатовые": {
        "size": ["eagle", "goose"],
        "habitat": ["water", "coast"],
        "primary_color": ["black"],
        "beak_shape": ["hooked"],
        "leg_color": ["dark"],
    },
    "Цаплевые": {
        "size": ["eagle", "goose", "crow"],
        "habitat": ["wetland", "water"],
        "primary_color": ["gray", "white"],
        "beak_shape": ["long"],
        "leg_color": ["yellow"],
    },
    "Цветные бекасы": {
        "size": ["sparrow"],
        "habitat": ["wetland"],
        "primary_color": ["brown", "white"],
        "beak_shape": ["long"],
        "leg_color": ["green"],
    },
    "Цистиколы": {
        "size": ["tiny", "sparrow"],
        "habitat": ["field", "wetland"],
        "primary_color": ["brown"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Чайковые": {
        "size": ["crow", "goose"],
        "habitat": ["water", "coast", "urban"],
        "primary_color": ["white", "gray"],
        "beak_shape": ["medium"],
        "leg_color": ["yellow"],
    },
    "Щурковые": {
        "size": ["sparrow", "thrush"],
        "habitat": ["field", "water"],
        "primary_color": ["green", "yellow", "blue"],
        "beak_shape": ["long"],
        "leg_color": ["dark"],
    },
    "Яканы": {
        "size": ["crow"],
        "habitat": ["wetland", "water"],
        "primary_color": ["brown", "white"],
        "beak_shape": ["medium"],
        "leg_color": ["green"],
    },
    "Ястребиные": {
        "size": ["eagle", "crow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown"],
        "beak_shape": ["hooked"],
        "leg_color": ["yellow"],
    },
}

GENUS_PATCHES: dict[str, dict[str, list[str]]] = {
    "Parus": {"primary_color": ["black", "white", "yellow", "green"], "size": ["tiny", "sparrow"]},
    "Cyanistes": {"primary_color": ["blue", "yellow", "white"], "size": ["tiny"]},
    "Poecile": {"primary_color": ["black", "white", "gray"], "size": ["tiny", "sparrow"]},
    "Periparus": {"primary_color": ["black", "white"], "size": ["tiny"]},
    "Lophophanes": {"primary_color": ["gray", "brown", "black", "white"], "size": ["tiny"]},
    "Corvus": {"size": ["crow"], "primary_color": ["black"], "habitat": ["forest", "field", "urban"]},
    "Coloeus": {
        "size": ["crow", "sparrow"],
        "primary_color": ["black", "gray"],
        "habitat": ["urban", "field", "forest"],
        "beak_shape": ["medium"],
    },
    "Pica": {
        "size": ["crow"],
        "primary_color": ["black", "white"],
        "habitat": ["forest", "field", "urban"],
    },
    "Garrulus": {
        "size": ["crow", "thrush"],
        "primary_color": ["brown", "blue", "white"],
        "beak_shape": ["medium"],
    },
    "Nucifraga": {
        "size": ["crow", "thrush"],
        "primary_color": ["brown", "white"],
        "beak_shape": ["medium"],
    },
    "Pyrrhocorax": {
        "size": ["crow"],
        "habitat": ["mountain", "field"],
        "primary_color": ["black"],
        "beak_shape": ["medium"],
        "leg_color": ["pink"],
    },
    "Turdus": {"size": ["thrush"], "habitat": ["forest", "urban", "field"]},
    "Erithacus": {"size": ["tiny", "sparrow"], "primary_color": ["orange", "brown", "gray"]},
    "Luscinia": {"primary_color": ["brown", "blue", "red"]},
    "Phoenicurus": {"primary_color": ["gray", "orange", "black"]},
    "Oenanthe": {"habitat": ["field", "mountain"], "primary_color": ["gray", "white", "black"]},
    "Saxicola": {"habitat": ["field", "wetland"], "primary_color": ["black", "brown", "white"]},
    "Regulus": {"size": ["tiny"]},
    "Troglodytes": {"size": ["tiny"]},
    "Aegithalos": {"size": ["tiny"]},
    "Certhia": {"size": ["tiny", "sparrow"]},
    "Picoides": {"primary_color": ["black", "white"]},
    "Dendrocopos": {"primary_color": ["black", "white", "red"], "habitat": ["forest", "urban"]},
    "Dryobates": {"size": ["sparrow"], "primary_color": ["black", "white", "red"]},
    "Dryocopus": {"size": ["crow"], "primary_color": ["black", "red"], "habitat": ["forest"]},
    "Picus": {"size": ["thrush", "crow"], "primary_color": ["green", "gray"], "habitat": ["forest", "urban"]},
    "Jynx": {"primary_color": ["brown", "gray"], "beak_shape": ["medium"]},
    "Cygnus": {"size": ["goose", "eagle"], "primary_color": ["white"], "habitat": ["water", "urban"]},
    "Anser": {"size": ["goose"], "primary_color": ["gray", "brown"]},
    "Branta": {"size": ["goose"], "primary_color": ["black", "white"]},
    "Anas": {"primary_color": ["brown", "green", "gray"]},
    "Mareca": {"primary_color": ["brown", "gray"]},
    "Spatula": {"primary_color": ["brown", "green"]},
    "Aythya": {"primary_color": ["black", "brown", "gray"]},
    "Bucephala": {"primary_color": ["black", "white"]},
    "Melanitta": {"primary_color": ["black"], "habitat": ["water", "coast"]},
    "Somateria": {"primary_color": ["black", "white", "brown"], "habitat": ["water", "coast"]},
    "Mergus": {"primary_color": ["black", "white", "gray"], "beak_shape": ["long"]},
    "Mergellus": {"primary_color": ["white", "black"], "beak_shape": ["medium"]},
    "Tadorna": {"primary_color": ["white", "black", "orange"], "leg_color": ["pink"]},
    "Buteo": {"size": ["eagle", "crow"]},
    "Aquila": {"size": ["eagle"]},
    "Haliaeetus": {
        "size": ["eagle"],
        "habitat": ["water", "coast", "forest"],
        "primary_color": ["brown", "white"],
    },
    "Accipiter": {"size": ["crow", "sparrow"]},
    "Circus": {"habitat": ["field", "wetland"], "size": ["eagle", "crow"]},
    "Gyps": {"size": ["eagle"], "habitat": ["mountain", "field"], "primary_color": ["brown", "white"]},
    "Gypaetus": {"size": ["eagle"], "habitat": ["mountain"], "primary_color": ["brown", "orange"]},
    "Pandion": {"habitat": ["water", "coast"], "primary_color": ["brown", "white"]},
    "Falco": {"size": ["crow", "sparrow"], "primary_color": ["gray", "brown"]},
    "Strix": {"primary_color": ["brown", "gray"], "size": ["crow"]},
    "Asio": {"primary_color": ["brown"], "habitat": ["forest", "field"]},
    "Bubo": {"size": ["eagle", "crow"]},
    "Otus": {"size": ["sparrow", "thrush"]},
    "Glaucidium": {"size": ["sparrow"], "primary_color": ["brown", "white"]},
    "Athene": {"size": ["sparrow", "crow"], "habitat": ["field", "urban", "forest"]},
    "Ciconia": {"primary_color": ["white", "black"], "leg_color": ["pink"]},
    "Grus": {"size": ["eagle"], "primary_color": ["gray"]},
    "Leucogeranus": {"size": ["eagle"], "primary_color": ["white"]},
    "Anthropoides": {"primary_color": ["gray", "black"]},
    "Ardea": {"size": ["eagle", "goose"], "primary_color": ["gray", "white"]},
    "Egretta": {"size": ["goose", "crow"], "primary_color": ["white"]},
    "Botaurus": {"size": ["crow", "goose"], "primary_color": ["brown", "yellow"]},
    "Phalacrocorax": {"primary_color": ["black"]},
    "Larus": {"primary_color": ["white", "gray"], "habitat": ["water", "coast", "urban"]},
    "Chroicocephalus": {
        "primary_color": ["white", "gray"],
        "leg_color": ["pink"],
        "habitat": ["water", "urban", "wetland"],
    },
    "Chlidonias": {"habitat": ["wetland", "water"], "primary_color": ["black", "gray", "white"]},
    "Sterna": {"primary_color": ["white", "gray"], "leg_color": ["pink"]},
    "Fringilla": {"primary_color": ["brown", "gray", "green"], "habitat": ["forest", "urban", "field"]},
    "Carduelis": {"primary_color": ["yellow", "black", "red", "brown"]},
    "Spinus": {"primary_color": ["yellow", "green", "black"]},
    "Chloris": {"primary_color": ["green", "yellow"]},
    "Pyrrhula": {"primary_color": ["gray", "red", "black"], "habitat": ["forest", "urban"]},
    "Coccothraustes": {"primary_color": ["brown", "gray"], "beak_shape": ["thick"]},
    "Carpodacus": {"primary_color": ["red", "brown"]},
    "Acanthis": {"primary_color": ["brown", "red", "white"]},
    "Loxia": {"beak_shape": ["crossbill"], "primary_color": ["red", "yellow", "green"]},
    "Emberiza": {"habitat": ["field", "forest"], "beak_shape": ["thick"]},
    "Plectrophenax": {
        "habitat": ["tundra", "coast", "field"],
        "primary_color": ["white", "black"],
    },
    "Calcarius": {"habitat": ["tundra", "field"], "primary_color": ["brown", "black", "white"]},
    "Motacilla": {"habitat": ["wetland", "field", "urban", "water"]},
    "Anthus": {"habitat": ["field", "tundra"], "primary_color": ["brown"]},
    "Alauda": {"habitat": ["field"], "primary_color": ["brown"]},
    "Lullula": {"habitat": ["forest", "field"], "primary_color": ["brown"]},
    "Eremophila": {"habitat": ["field", "tundra", "mountain"], "primary_color": ["brown", "yellow", "black"]},
    "Passer": {"habitat": ["urban", "field"], "beak_shape": ["thick"]},
    "Sturnus": {"habitat": ["urban", "field"], "primary_color": ["black"], "beak_shape": ["medium"]},
    "Hirundo": {"habitat": ["urban", "field", "water"], "primary_color": ["black", "white", "orange"]},
    "Delichon": {"habitat": ["urban", "mountain"], "primary_color": ["black", "white"]},
    "Riparia": {"habitat": ["water", "field"], "primary_color": ["brown", "white"]},
    "Apus": {"habitat": ["urban", "field"], "primary_color": ["black"]},
    "Columba": {"size": ["thrush", "crow"], "habitat": ["urban", "forest", "field"]},
    "Streptopelia": {"size": ["thrush", "sparrow"], "habitat": ["urban", "forest", "field"]},
    "Cuculus": {"habitat": ["forest", "field"]},
    "Alcedo": {"primary_color": ["blue", "orange"], "habitat": ["water"]},
    "Upupa": {"primary_color": ["orange", "black", "white"]},
    "Merops": {"primary_color": ["green", "yellow", "blue"], "habitat": ["field", "water"]},
    "Coracias": {"size": ["crow"], "primary_color": ["blue", "brown"], "habitat": ["field", "forest"]},
    "Oriolus": {"primary_color": ["yellow", "black"], "size": ["thrush"]},
    "Bombycilla": {"primary_color": ["gray", "brown", "yellow"], "habitat": ["forest", "urban"]},
    "Sitta": {"primary_color": ["gray", "white", "brown"]},
    "Lanius": {"beak_shape": ["hooked"]},
    "Lagopus": {
        "habitat": ["tundra", "mountain", "field"],
        "primary_color": ["white", "brown"],
        "size": ["crow"],
    },
    "Tetrao": {"size": ["goose", "crow"], "habitat": ["forest"], "primary_color": ["black", "brown"]},
    "Lyrurus": {"size": ["crow"], "primary_color": ["black"], "habitat": ["forest", "field"]},
    "Tetrastes": {"size": ["crow", "thrush"], "habitat": ["forest"]},
    "Phasianus": {"size": ["crow"], "habitat": ["field", "forest"], "primary_color": ["brown", "green"]},
    "Perdix": {"habitat": ["field"], "primary_color": ["gray", "brown"]},
    "Alectoris": {"habitat": ["mountain", "field"], "primary_color": ["gray", "brown"]},
    "Tetraogallus": {"size": ["goose", "crow"], "habitat": ["mountain"], "primary_color": ["gray", "brown"]},
    "Fulica": {
        "size": ["crow"],
        "habitat": ["water", "wetland", "urban"],
        "primary_color": ["black"],
        "beak_shape": ["medium"],
        "leg_color": ["green"],
    },
    "Gallinula": {
        "habitat": ["water", "wetland", "urban"],
        "primary_color": ["black", "brown"],
        "leg_color": ["green"],
    },
    "Crex": {"habitat": ["field", "wetland"], "primary_color": ["brown"]},
    "Vanellus": {"size": ["crow"], "habitat": ["field", "wetland"], "primary_color": ["black", "white", "green"]},
    "Gallinago": {"beak_shape": ["long"], "habitat": ["wetland"]},
    "Numenius": {"size": ["crow", "goose"], "beak_shape": ["long"], "habitat": ["wetland", "field", "coast"]},
    "Limosa": {"size": ["crow"], "beak_shape": ["long"]},
    "Tringa": {"beak_shape": ["long"], "leg_color": ["yellow", "green"]},
    "Calidris": {"size": ["sparrow"], "beak_shape": ["medium"]},
    "Haematopus": {"primary_color": ["black", "white"], "leg_color": ["pink"]},
    "Recurvirostra": {"primary_color": ["black", "white"], "leg_color": ["dark"], "beak_shape": ["long"]},
    "Himantopus": {"primary_color": ["black", "white"], "leg_color": ["pink"], "beak_shape": ["long"]},
    "Gavia": {"size": ["goose"], "habitat": ["water", "coast"]},
    "Podiceps": {"size": ["crow", "goose"], "habitat": ["water"]},
    "Tachybaptus": {"size": ["sparrow", "crow"], "habitat": ["water", "wetland"]},
    "Pelecanus": {"size": ["eagle"], "beak_shape": ["flat"], "primary_color": ["white"]},
    "Platalea": {"primary_color": ["white"], "beak_shape": ["flat"]},
    "Plegadis": {"primary_color": ["brown"], "beak_shape": ["long"]},
    "Phoenicopterus": {"primary_color": ["pink", "white"], "leg_color": ["pink"]},
    "Uria": {"primary_color": ["black", "white"], "habitat": ["water", "coast"]},
    "Alca": {"primary_color": ["black", "white"]},
    "Fratercula": {"primary_color": ["black", "white"], "beak_shape": ["thick"], "leg_color": ["pink"]},
    "Cepphus": {"primary_color": ["black", "white"]},
    "Stercorarius": {"habitat": ["coast", "water", "tundra"]},
    "Prunella": {"primary_color": ["brown", "gray"]},
    "Phylloscopus": {"size": ["tiny", "sparrow"]},
    "Acrocephalus": {"habitat": ["wetland"]},
    "Locustella": {"habitat": ["wetland", "field"]},
    "Sylvia": {"habitat": ["forest", "field"]},
    "Curruca": {"habitat": ["forest", "field"]},
    "Ficedula": {"primary_color": ["black", "white", "gray"]},
    "Muscicapa": {"primary_color": ["gray", "brown"]},
    "Cinclus": {"habitat": ["water", "mountain"]},
    "Tichodroma": {"habitat": ["mountain"], "primary_color": ["gray", "red"]},
    "Montifringilla": {"habitat": ["mountain"], "primary_color": ["brown", "white", "gray"]},
    "Leucosticte": {"habitat": ["mountain"], "primary_color": ["brown", "gray"]},
}

# Whole colour adjectives only. Stems must not match inside «малый», «синица», «белохвост».
_RU_WORD = "А-Яа-яЁё"


def _ru_color_word(forms: str) -> re.Pattern[str]:
    return re.compile(rf"(?<![{_RU_WORD}])(?:{forms})(?![{_RU_WORD}])", re.IGNORECASE)


RU_COLOR_PATTERNS: list[tuple[re.Pattern[str], list[str]]] = [
    (_ru_color_word(r"чёрн(?:ый|ая|ое|ые)|черн(?:ый|ая|ое|ые)"), ["black"]),
    (_ru_color_word(r"бел(?:ый|ая|ое|ые)"), ["white"]),
    (_ru_color_word(r"сер(?:ый|ая|ое|ые)|сиз(?:ый|ая|ое|ые)"), ["gray"]),
    (_ru_color_word(r"красн(?:ый|ая|ое|ые)|ал(?:ый|ая|ое|ые)"), ["red"]),
    (_ru_color_word(r"син(?:ий|яя|ее|ие)|лазурн(?:ый|ая|ое|ые)|голуб(?:ой|ая|ое|ые)"), ["blue"]),
    (_ru_color_word(r"жёлт(?:ый|ая|ое|ые)|желт(?:ый|ая|ое|ые)"), ["yellow"]),
    (_ru_color_word(r"зелён(?:ый|ая|ое|ые)|зелен(?:ый|ая|ое|ые)"), ["green"]),
    (_ru_color_word(r"оранжев(?:ый|ая|ое|ые)|рыж(?:ий|ая|ее|ие)"), ["orange"]),
    (_ru_color_word(r"розов(?:ый|ая|ое|ые)"), ["pink"]),
    (_ru_color_word(r"бур(?:ый|ая|ое|ые)"), ["brown"]),
]

HABITAT_NAME_PATTERNS: list[tuple[re.Pattern[str], list[str]]] = [
    (re.compile(r"горн|альпийск|скальн|улар|стенолаз", re.I), ["mountain"]),
    (re.compile(r"тундр|полярн|лапланд", re.I), ["tundra"]),
    (re.compile(r"морск|океан|полярн.?чайк", re.I), ["coast", "water"]),
    (re.compile(r"болот|камыш", re.I), ["wetland"]),
    (re.compile(r"речн|озёр|озер", re.I), ["water"]),
    (re.compile(r"полев|лугов|степн", re.I), ["field"]),
    (re.compile(r"лесн", re.I), ["forest"]),
    (re.compile(r"город|домов", re.I), ["urban"]),
]

URBAN_SCI_NAMES = {
    "Parus major",
    "Cyanistes caeruleus",
    "Passer domesticus",
    "Passer montanus",
    "Corvus cornix",
    "Corvus corax",
    "Corvus frugilegus",
    "Coloeus monedula",
    "Pica pica",
    "Sturnus vulgaris",
    "Columba livia",
    "Streptopelia decaocto",
    "Turdus merula",
    "Turdus pilaris",
    "Fringilla coelebs",
    "Chloris chloris",
    "Carduelis carduelis",
    "Pyrrhula pyrrhula",
    "Bombycilla garrulus",
    "Motacilla alba",
    "Phoenicurus ochruros",
    "Erithacus rubecula",
    "Apus apus",
    "Hirundo rustica",
    "Delichon urbicum",
    "Dendrocopos major",
    "Picus viridis",
    "Sitta europaea",
    "Garrulus glandarius",
    "Larus ridibundus",
    "Chroicocephalus ridibundus",
    "Anas platyrhynchos",
    "Cygnus olor",
    "Fulica atra",
    "Gallinula chloropus",
    "Falco tinnunculus",
    "Accipiter nisus",
    "Asio otus",
    "Athene noctua",
    "Tyto alba",
}

FALLBACK = {
    "size": ["sparrow"],
    "habitat": ["field"],
    "primary_color": ["brown"],
    "beak_shape": ["medium"],
    "leg_color": ["dark"],
}

SCI_FALLBACKS: dict[str, dict[str, list[str]]] = {
    "Onychoprion aleutica": {
        "size": ["crow", "sparrow"],
        "habitat": ["water", "coast"],
        "primary_color": ["black", "white"],
        "beak_shape": ["medium"],
        "leg_color": ["dark"],
    },
    "Poecile montana": {
        "size": ["tiny", "sparrow"],
        "habitat": ["forest", "urban"],
        "primary_color": ["black", "white", "gray"],
        "beak_shape": ["thin"],
        "leg_color": ["dark"],
    },
    "Acanthis cabaret": {
        "size": ["sparrow"],
        "habitat": ["forest", "field"],
        "primary_color": ["brown", "red"],
        "beak_shape": ["thick"],
        "leg_color": ["dark"],
    },
}


def unique(values: list[str]) -> list[str]:
    return list(dict.fromkeys(values))


def merge_traits(
    base: dict[str, list[str]],
    patch: dict[str, list[str]],
    *,
    union: bool = False,
) -> dict[str, list[str]]:
    merged = {key: list(values) for key, values in base.items()}
    for key, values in patch.items():
        if union and key in UNION_KEYS and key in merged:
            merged[key] = unique(merged[key] + list(values))
        else:
            merged[key] = unique(list(values))
    return merged


def genus_of(scientific_name: str) -> str:
    return scientific_name.split()[0] if scientific_name else ""


def colors_from_ru_name(common_name_ru: str) -> list[str]:
    found: list[str] = []
    for pattern, colors in RU_COLOR_PATTERNS:
        if pattern.search(common_name_ru):
            found.extend(colors)
    return unique(found)


def habitats_from_ru_name(common_name_ru: str) -> list[str]:
    found: list[str] = []
    for pattern, habitats in HABITAT_NAME_PATTERNS:
        if pattern.search(common_name_ru):
            found.extend(habitats)
    return unique(found)


def season_from_status(status: str) -> list[str]:
    if status == "vagrant":
        return ["migration"]
    if status == "extinct_local":
        return ["migration"]
    return ["breeding", "winter"]


def maybe_multicolor(colors: list[str]) -> list[str]:
    distinct = [color for color in colors if color != "multicolor"]
    if len(distinct) >= 3 and "multicolor" not in colors:
        return distinct + ["multicolor"]
    return colors


def infer_traits(species: dict, overrides: dict[str, dict[str, list[str]]]) -> dict[str, list[str]]:
    order = species.get("order_name") or ""
    family = species.get("family_ru") or ""
    scientific = species.get("scientific_name") or ""
    species_id = species["id"]
    genus = genus_of(scientific)
    name = species.get("common_name_ru") or ""

    traits = dict(FALLBACK)
    if scientific in SCI_FALLBACKS:
        traits = merge_traits(traits, SCI_FALLBACKS[scientific])
    if order in ORDER_DEFAULTS:
        traits = merge_traits(traits, ORDER_DEFAULTS[order])
    if family in FAMILY_PATCHES:
        traits = merge_traits(traits, FAMILY_PATCHES[family])
    if genus in GENUS_PATCHES:
        genus_patch = GENUS_PATCHES[genus]
        habitat_patch = {"habitat": genus_patch["habitat"]} if "habitat" in genus_patch else {}
        rest = {key: values for key, values in genus_patch.items() if key != "habitat"}
        if rest:
            traits = merge_traits(traits, rest)
        if habitat_patch:
            traits = merge_traits(traits, habitat_patch, union=True)

    name_habitats = habitats_from_ru_name(name)
    if name_habitats:
        traits = merge_traits(traits, {"habitat": name_habitats}, union=True)
    if scientific in URBAN_SCI_NAMES:
        traits = merge_traits(traits, {"habitat": ["urban"]}, union=True)

    name_colors = colors_from_ru_name(name)
    if name_colors:
        traits = merge_traits(traits, {"primary_color": name_colors}, union=True)

    override = overrides.get(species_id) or overrides.get(scientific)
    if override:
        traits = merge_traits(traits, override)

    for key in REQUIRED_TRAIT_KEYS:
        if key not in traits or not traits[key]:
            traits[key] = list(FALLBACK[key])
    if not traits.get("beak_shape"):
        traits["beak_shape"] = list(FALLBACK["beak_shape"])
    if not traits.get("leg_color"):
        traits["leg_color"] = list(FALLBACK["leg_color"])

    traits["primary_color"] = maybe_multicolor(traits.get("primary_color", []))
    traits["season_hint"] = season_from_status(species.get("breeding_status") or "nesting")
    return {key: unique(values) for key, values in traits.items() if values}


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
    parser.add_argument("--species", type=Path, default=DEFAULT_SPECIES, help="Input species_ru_v1.json")
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT, help="Output traits_ru_v1.json")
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
