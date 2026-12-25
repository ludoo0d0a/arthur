#!/usr/bin/env python3
"""Canonical EN/FR wording for WFF UserConfigurations editor labels.

Bake (`encode_wff_webp.sh`) and `sync_wff_strings.py` both write
`values/strings.xml` + `values-fr/strings.xml` from this module so faces stay
consistent and each locale stays in its own language.

Proper nouns (font family names, product titles like Genart / Superdrive) keep
the same spelling in both locales.
"""

from __future__ import annotations

import argparse
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
FACES_ROOT = ROOT / "watchfaces"

# Shared configuration axis labels (option ids / string resource names).
SHARED_EN: dict[str, str] = {
    "cfg_palette": "Palette",
    "cfg_time_position": "Time position",
    "cfg_pos_top": "Top",
    "cfg_pos_upper": "Upper",
    "cfg_pos_center": "Center",
    "cfg_pos_lower": "Lower",
    "cfg_pos_bottom": "Bottom",
    "cfg_time_format": "Time format",
    "cfg_time_format_device": "System",
    "cfg_time_format_12": "12-hour (AM/PM)",
    "cfg_time_format_24": "24-hour",
    "cfg_display_style": "Display",
    "cfg_display_digital": "Digital",
    "cfg_display_classic": "Digital",
    "cfg_display_analog": "Analog",
    "cfg_type_scale": "Text size",
    "cfg_type_compact": "Compact",
    "cfg_type_classic": "Classic",
    "cfg_type_bold": "Bold",
    "cfg_clock_color": "Time color",
    "cfg_clock_font": "Time font",
    "cfg_clock_font_inter": "Inter",
    "cfg_clock_font_space": "Space Grotesk",
    "cfg_clock_font_playfair": "Playfair Display",
    "cfg_clock_font_jetbrains": "JetBrains Mono",
    "cfg_clock_font_bebas": "Bebas Neue",
    "flavor_digital": "Digital",
    "flavor_digital_bold": "Digital Bold",
    "flavor_analog": "Analog",
    "flavor_spring_digital": "Spring Digital",
    "flavor_autumn_digital": "Autumn Digital",
    "flavor_winter_analog": "Winter Analog",
    "complication_one_label": "Info",
}

SHARED_FR: dict[str, str] = {
    "cfg_palette": "Palette",
    "cfg_time_position": "Position de l’heure",
    "cfg_pos_top": "Tout en haut",
    "cfg_pos_upper": "En haut",
    "cfg_pos_center": "Centre",
    "cfg_pos_lower": "En bas",
    "cfg_pos_bottom": "Tout en bas",
    "cfg_time_format": "Format d’heure",
    "cfg_time_format_device": "Système",
    "cfg_time_format_12": "12 heures (AM/PM)",
    "cfg_time_format_24": "24 heures",
    "cfg_display_style": "Affichage",
    "cfg_display_digital": "Numérique",
    "cfg_display_classic": "Numérique",
    "cfg_display_analog": "Analogique",
    "cfg_type_scale": "Taille du texte",
    "cfg_type_compact": "Compacte",
    "cfg_type_classic": "Classique",
    "cfg_type_bold": "Gras",
    "cfg_clock_color": "Couleur de l’heure",
    "cfg_clock_font": "Police de l’heure",
    "cfg_clock_font_inter": "Inter",
    "cfg_clock_font_space": "Space Grotesk",
    "cfg_clock_font_playfair": "Playfair Display",
    "cfg_clock_font_jetbrains": "JetBrains Mono",
    "cfg_clock_font_bebas": "Bebas Neue",
    "flavor_digital": "Numérique",
    "flavor_digital_bold": "Numérique gras",
    "flavor_analog": "Analogique",
    "flavor_spring_digital": "Printemps numérique",
    "flavor_autumn_digital": "Automne numérique",
    "flavor_winter_analog": "Hiver analogique",
    "complication_one_label": "Infos",
}

# Hand-authored Futurist axes (not rewritten by bake).
FUTURIST_EN: dict[str, str] = {
    "cfg_background": "Background",
    "cfg_background_0": "Lit Lattice",
    "cfg_background_1": "Plasma Nova",
    "cfg_background_2": "Superdrive",
    "cfg_palette": "Palette",
    "cfg_palette_0": "Theme",
    "cfg_palette_1": "Ice",
    "cfg_palette_2": "Violet",
    "cfg_palette_3": "Gold",
    "cfg_palette_4": "Silver",
    "cfg_format": "Format",
    "cfg_format_0": "Blocks",
    "cfg_format_1": "Digital",
}

FUTURIST_FR: dict[str, str] = {
    "cfg_background": "Fond",
    "cfg_background_0": "Grille lumineuse",
    "cfg_background_1": "Plasma nova",
    "cfg_background_2": "Superdrive",
    "cfg_palette": "Palette",
    "cfg_palette_0": "Thème",
    "cfg_palette_1": "Glace",
    "cfg_palette_2": "Violet",
    "cfg_palette_3": "Or",
    "cfg_palette_4": "Argent",
    "cfg_format": "Format",
    "cfg_format_0": "Blocs",
    "cfg_format_1": "Numérique",
}

# EN label → FR for palette / clock-color option values (and listing copy).
# Keep proper nouns / brand-like names when a natural French form would be worse.
LABEL_FR: dict[str, str] = {
    # Palettes / backgrounds
    "Ocean": "Océan",
    "Ice": "Glace",
    "Teal Mist": "Brume turquoise",
    "Aurora Glow": "Lueur d’aurore",
    "Aurora Neon": "Aurore néon",
    "Deep Sea": "Mer profonde",
    "Deep Blue": "Bleu profond",
    "Indigo Night": "Nuit indigo",
    "Soft Violet": "Violet doux",
    "Cosmic Dust": "Poussière cosmique",
    "Blue Haze": "Brume bleue",
    "Amber Ember": "Ambre",
    "Golden Dusk": "Crépuscule doré",
    "Copper Glow": "Lueur cuivrée",
    "Solar Flare": "Éclat solaire",
    "Candlelight": "Bougie",
    "Rose Dusk": "Crépuscule rose",
    "Slate": "Ardoise",
    "Midnight Silk": "Soie de minuit",
    "Champagne": "Champagne",
    "Soft Night": "Nuit douce",
    "Night Ambient": "Nuit douce",
    "Pastel Bright": "Pastel",
    "Neon Spectrum": "Spectre néon",
    "Prism": "Prisme",
    "Spring": "Printemps",
    "Summer": "Été",
    "Autumn": "Automne",
    "Winter": "Hiver",
    "Lit Lattice": "Grille lumineuse",
    "Plasma Nova": "Plasma nova",
    "Superdrive": "Superdrive",
    "Theme": "Thème",
    "Gold": "Or",
    "Silver": "Argent",
    "Violet": "Violet",
    "Blocks": "Blocs",
    "Digital": "Numérique",
    "Background": "Fond",
    "Format": "Format",
    "Palette": "Palette",
    # Clock colors
    "Soft White": "Blanc doux",
    "Soft Gold": "Or doux",
    "Pearl": "Perle",
    "Ice Bright": "Glace claire",
    "Cyan Deep": "Cyan profond",
    "Pale Teal": "Turquoise pâle",
    "Teal": "Turquoise",
    "Teal Deep": "Turquoise profond",
    "Mint": "Menthe",
    "Aurora": "Aurore",
    "Pale Blue": "Bleu pâle",
    "Sky": "Ciel",
    "Blue": "Bleu",
    "Cream": "Crème",
    "Amber": "Ambre",
    "Indigo": "Indigo",
    "Soft Pink": "Rose doux",
    "Lavender": "Lavande",
    "Indigo Bright": "Indigo clair",
    "Indigo Deep": "Indigo profond",
    "Pale Violet": "Violet pâle",
    "Violet Bright": "Violet clair",
    "Violet Deep": "Violet profond",
    "Pale Pink": "Rose pâle",
    "Pink": "Rose",
    "Rose": "Rose",
    "Golden": "Doré",
    "Copper": "Cuivre",
    "Warm Ember": "Braise chaude",
    "Pale Gold": "Or pâle",
    "Amber Deep": "Ambre profond",
    "Honey": "Miel",
    "Pale Copper": "Cuivre pâle",
    "Copper Bright": "Cuivre clair",
    "Copper Deep": "Cuivre profond",
    "Pale Ember": "Braise pâle",
    "Ember": "Braise",
    "Ember Deep": "Braise profonde",
    "Sand": "Sable",
    "Warm Gray": "Gris chaud",
    "Glow": "Lueur",
    "Pale Rose": "Rose pâle",
    "Rose Bright": "Rose clair",
    "Rose Deep": "Rose profond",
    "Slate Mid": "Ardoise moyenne",
    "Champagne Mid": "Champagne moyen",
    "Mauve": "Mauve",
    "Fuchsia": "Fuchsia",
    "Blush": "Blush",
    "Neon Pink": "Rose néon",
    "Cyan": "Cyan",
    "Magenta": "Magenta",
    "Lime": "Citron vert",
    "Orange": "Orange",
    "Spring Bright": "Printemps clair",
    "Spring Deep": "Printemps profond",
    "Summer Bright": "Été clair",
    "Summer Deep": "Été profond",
    "Autumn Bright": "Automne clair",
    "Autumn Deep": "Automne profond",
    "Winter Bright": "Hiver clair",
    "Winter Deep": "Hiver profond",
    "Leaf": "Feuille",
    "Forest": "Forêt",
    "Harvest": "Moisson",
    "Berry": "Baie",
    "Bright Blue": "Bleu vif",
}

# Terms that must never appear as user-facing EN labels (internal / jargon).
FORBIDDEN_EN_SUBSTRINGS = (
    "AmbientDark",
    "format heure",
    "gen 21",
    "Medium quality",
    "Night Ambient",
    "Pastel Bright",  # prefer Soft Night / Pastel marketing names in face labels
)

OBSOLETE_KEYS = (
    "cfg_clock_font_device",
    "cfg_clock_font_light",
    "cfg_clock_font_medium",
    "cfg_clock_font_bold",
    "cfg_clock_font_condensed",
)


def fr_label(en: str) -> str:
    if en in LABEL_FR:
        return LABEL_FR[en]
    # Fonts / unknown proper nouns: keep EN.
    return en


def _upsert_strings(path: Path, entries: dict[str, str], drop_palette_from: int | None = None) -> None:
    if path.is_file():
        text = path.read_text(encoding="utf-8")
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        text = '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n</resources>\n'

    if drop_palette_from is not None:
        for i in range(drop_palette_from, 5):
            text = re.sub(
                rf'\s*<string name="cfg_palette_{i}">.*?</string>\n?',
                "\n",
                text,
            )

    for obsolete in OBSOLETE_KEYS:
        text = re.sub(rf'\s*<string name="{obsolete}">.*?</string>', "", text)

    for name, value in entries.items():
        # Escape XML special chars in values.
        safe = (
            value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        )
        pattern = rf'(<string name="{name}">)(.*?)(</string>)'
        repl = rf"\g<1>{safe}\g<3>"
        if re.search(pattern, text):
            text = re.sub(pattern, repl, text, count=1)
        else:
            text = text.replace(
                "</resources>",
                f'    <string name="{name}">{safe}</string>\n</resources>',
            )

    # Normalize blank lines a bit.
    text = re.sub(r"\n{3,}", "\n\n", text)
    path.write_text(text, encoding="utf-8")


def write_shared_face_strings(
    face_res: Path,
    *,
    palette_labels_en: list[str],
    clock_labels_en: list[str],
    preserve_identity: bool = True,
) -> None:
    """Write values/ + values-fr/ cfg_* (and flavors) for a shared-template face."""
    values = face_res / "values" / "strings.xml"
    values_fr = face_res / "values-fr" / "strings.xml"

    en: dict[str, str] = dict(SHARED_EN)
    fr: dict[str, str] = dict(SHARED_FR)
    for i, label in enumerate(palette_labels_en):
        en[f"cfg_palette_{i}"] = label
        fr[f"cfg_palette_{i}"] = fr_label(label)
    for i, label in enumerate(clock_labels_en):
        en[f"cfg_clock_color_{i}"] = label
        fr[f"cfg_clock_color_{i}"] = fr_label(label)

    drop_from = len(palette_labels_en)
    _upsert_strings(values, en, drop_palette_from=drop_from)

    # FR file: identity strings stay product names; cfg_* fully French.
    fr_identity: dict[str, str] = {}
    if preserve_identity and values.is_file():
        # Copy app_name / watch_face_name from EN defaults (product names).
        tree = ET.parse(values)
        root = tree.getroot()
        for name in ("app_name", "watch_face_name"):
            node = root.find(f"./string[@name='{name}']")
            if node is not None and node.text:
                fr_identity[name] = node.text
    fr_all = {**fr_identity, **fr}
    _upsert_strings(values_fr, fr_all, drop_palette_from=drop_from)


def write_futurist_strings(face_res: Path) -> None:
    values = face_res / "values" / "strings.xml"
    values_fr = face_res / "values-fr" / "strings.xml"
    en = {
        "app_name": "Genart Futurist",
        "watch_face_name": "Futurist",
        **FUTURIST_EN,
    }
    fr = {
        "app_name": "Genart Futurist",
        "watch_face_name": "Futurist",
        **FUTURIST_FR,
    }
    _upsert_strings(values, en)
    _upsert_strings(values_fr, fr)


def parse_catalog_labels_from_kotlin() -> dict[str, tuple[list[str], list[str]]]:
    """Best-effort parse of palette + clock labels from WatchFaceScreenshotCatalog.kt."""
    catalog = (
        ROOT
        / "watchfaces/watchface-core/src/main/kotlin/fr/geoking/arthur/genart/watchface"
        / "WatchFaceScreenshotCatalog.kt"
    )
    text = catalog.read_text(encoding="utf-8")
    entries: dict[str, tuple[list[str], list[str]]] = {}
    # Split on Entry( blocks after the list declaration.
    for match in re.finditer(
        r'slug\s*=\s*"(?P<slug>[^"]+)"(?P<body>.*?)(?=\n\s*Entry\(|\n\s*\)\s*\n)',
        text,
        re.S,
    ):
        slug = match.group("slug")
        body = match.group("body")
        pal = re.search(
            r"paletteLabels\s*=\s*listOf\((?P<args>.*?)\)\s*,",
            body,
            re.S,
        )
        if not pal:
            continue
        palette = re.findall(r'"([^"]+)"', pal.group("args"))
        clock: list[str] = []
        for cm in re.finditer(
            r'(?:ClockColorOption|swatch|softWhite)\(\s*"([^"]+)"',
            body,
        ):
            clock.append(cm.group(1))
        # softWhite() helper expands to Soft White without a string arg in call site.
        if "softWhite()" in body:
            clock = ["Soft White"] + clock
        entries[slug] = (palette, clock)
    return entries


def sync_from_face_strings_en(slug: str) -> None:
    """Sync FR (+ rewrite shared EN keys) from the face's current EN palette/clock labels."""
    face = FACES_ROOT / f"face-{slug}"
    res = face / "src/main/res"
    if slug == "futurist":
        write_futurist_strings(res)
        return

    values = res / "values" / "strings.xml"
    tree = ET.parse(values)
    root = tree.getroot()

    def get(name: str) -> str | None:
        node = root.find(f"./string[@name='{name}']")
        return node.text if node is not None else None

    palette: list[str] = []
    for i in range(5):
        v = get(f"cfg_palette_{i}")
        if v is None:
            break
        palette.append(v)
    clock: list[str] = []
    for i in range(20):
        v = get(f"cfg_clock_color_{i}")
        if v is None:
            break
        clock.append(v)
    write_shared_face_strings(res, palette_labels_en=palette, clock_labels_en=clock)


def face_module_dirs() -> list[Path]:
    """Only real face modules (`face-<slug>/` with Android res), not `face-*.gradle`."""
    return sorted(
        p
        for p in FACES_ROOT.glob("face-*")
        if p.is_dir() and (p / "src/main/res").is_dir()
    )


def sync_all_checked_in() -> None:
    for face_dir in face_module_dirs():
        slug = face_dir.name.removeprefix("face-")
        sync_from_face_strings_en(slug)
        print(f"synced {slug}")


def assert_locale_purity(path: Path, locale: str) -> list[str]:
    """Return list of problem descriptions for a strings.xml."""
    problems: list[str] = []
    if not path.is_file():
        return [f"missing {path}"]
    tree = ET.parse(path)
    for node in tree.getroot().findall("string"):
        name = node.get("name") or ""
        value = (node.text or "").strip()
        if not name.startswith(("cfg_", "flavor_", "complication_")):
            continue
        if locale == "en":
            low = value.lower()
            if "format heure" in low:
                problems.append(f"{name}: French leak in EN ({value!r})")
            for bad in FORBIDDEN_EN_SUBSTRINGS:
                if bad.lower() in value.lower() and bad.lower() in (
                    "ambientdark",
                    "format heure",
                    "gen 21",
                    "medium quality",
                    "night ambient",
                ):
                    problems.append(f"{name}: forbidden jargon {bad!r} in {value!r}")
            # Night Ambient / Pastel Bright as exact palette option values.
            if value in ("Night Ambient", "Pastel Bright", "AmbientDark"):
                problems.append(f"{name}: prefer plain marketing label, got {value!r}")
        if locale == "fr":
            # English-only option words that should be translated when alone.
            english_only = {
                "Time position",
                "Time format",
                "Time color",
                "Time font",
                "Text size",
                "Device setting",
                "Display",
                "Upper",
                "Lower",
                "Bottom",
                "Top",
                "Center",
                "Digital",
                "Analog",
                "Compact",
                "Classic",
                "Bold",
                "System",
                "Info",
                "Background",
                "Blocks",
                "Theme",
                "Gold",
                "Silver",
                "Ocean",
                "Ice",
                "Spring",
                "Summer",
                "Autumn",
                "Winter",
            }
            if value in english_only:
                problems.append(f"{name}: untranslated EN in FR ({value!r})")
    return problems


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="cmd", required=True)

    sync = sub.add_parser("sync", help="Rewrite values + values-fr for all face modules")
    sync.add_argument("--slug", help="Only one face slug")

    check = sub.add_parser("check", help="Assert EN/FR locale purity")
    check.add_argument("--slug", help="Only one face slug")

    args = parser.parse_args(argv)

    if args.cmd == "sync":
        if args.slug:
            sync_from_face_strings_en(args.slug)
            print(f"synced {args.slug}")
        else:
            sync_all_checked_in()
        return 0

    if args.cmd == "check":
        slugs = [args.slug] if args.slug else [
            p.name.removeprefix("face-") for p in face_module_dirs()
        ]
        failed = 0
        for slug in slugs:
            res = FACES_ROOT / f"face-{slug}" / "src/main/res"
            for locale, rel in (("en", "values/strings.xml"), ("fr", "values-fr/strings.xml")):
                problems = assert_locale_purity(res / rel, locale)
                for p in problems:
                    print(f"{slug}/{locale}: {p}", file=sys.stderr)
                    failed += 1
        return 1 if failed else 0

    return 2


if __name__ == "__main__":
    raise SystemExit(main())
