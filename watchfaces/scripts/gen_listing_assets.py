#!/usr/bin/env python3
"""Generate Play Store listing assets for each Arthur watch face.

Outputs per slug under ``playstore/watchfaces/<slug>/`` and
``doc/playstore/watchfaces/<slug>/listings/1.0.0/``:

  - feature-graphic.png (1024×500)
  - screenshots/wear/screen/{en,fr}/*.png  (WO-G5: 1:1 RGB ≥384, no alpha)
  - listing texts (en-US + fr-FR)
  - copies icon-512.png into the listing pack metadata path

Usage:
  python3 watchfaces/scripts/gen_listing_assets.py
  python3 watchfaces/scripts/gen_listing_assets.py --slug aurora
"""

from __future__ import annotations

import argparse
import json
import shutil
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
VERSION = "1.0.0"

FACES: dict[str, dict[str, object]] = {
    "aurora": {
        "package": "fr.geoking.face.aurora",
        "title_en": "Genart Aurora",
        "title_fr": "Genart Aurora",
        "short_en": "Calm genart aurora dial for Wear OS",
        "short_fr": "Cadran genart aurore, calme, pour Wear OS",
        "full_en": """Genart Aurora is a battery-first Wear OS watch face built from generative art.

Soft aurora bands drift across a dark dial. Five palettes (Ocean, Ice, Teal Mist, Aurora Glow, Deep Sea), digital or analog time, and discrete text size — all in the system editor.

Ambient mode freezes a muted still with a readable clock. No account, no ads, no companion required.

Made by GeoKing · Privacy: https://arthur.geoking.fr/privacy.html
""",
        "full_fr": """Genart Aurora est un cadran Wear OS pensé pour la batterie, à partir d’art génératif.

Des bandes d’aurore glissent sur un fond sombre. Cinq palettes (Océan, Glace, Brume turquoise, Lueur d’aurore, Mer profonde), heure numérique ou analogique, et taille de texte discrète — tout dans l’éditeur système.

Le mode ambient fige une image atténuée avec une heure lisible. Pas de compte, pas de pub, pas de compagnon requis.

Par GeoKing · Confidentialité : https://arthur.geoking.fr/privacy.html
""",
        "bg": (8, 18, 28),
        "accent": (94, 234, 212),
    },
    "nebula": {
        "package": "fr.geoking.face.nebula",
        "title_en": "Genart Nebula",
        "title_fr": "Genart Nebula",
        "short_en": "Deep nebula genart dial for Wear OS",
        "short_fr": "Cadran genart nébuleuse pour Wear OS",
        "full_en": """Genart Nebula is a battery-first Wear OS watch face built from generative art.

Indigo clouds drift through a night sky dial. Five palettes (Indigo Night, Soft Violet, Deep Blue, Cosmic Dust, Blue Haze), digital or analog time, and discrete text size — all in the system editor.

Ambient mode freezes a muted still with a readable clock. No account, no ads, no companion required.

Made by GeoKing · Privacy: https://arthur.geoking.fr/privacy.html
""",
        "full_fr": """Genart Nebula est un cadran Wear OS pensé pour la batterie, à partir d’art génératif.

Des nuages indigo traversent un ciel nocturne. Cinq palettes (Nuit indigo, Violet doux, Bleu profond, Poussière cosmique, Brume bleue), heure numérique ou analogique, et taille de texte discrète — tout dans l’éditeur système.

Le mode ambient fige une image atténuée avec une heure lisible. Pas de compte, pas de pub, pas de compagnon requis.

Par GeoKing · Confidentialité : https://arthur.geoking.fr/privacy.html
""",
        "bg": (12, 8, 28),
        "accent": (196, 181, 253),
    },
    "fireflies": {
        "package": "fr.geoking.face.fireflies",
        "title_en": "Genart Fireflies",
        "title_fr": "Genart Fireflies",
        "short_en": "Warm fireflies genart dial for Wear OS",
        "short_fr": "Cadran genart lucioles, chaleureux, Wear OS",
        "full_en": """Genart Fireflies is a battery-first Wear OS watch face built from generative art.

Warm sparks drift over a dusk dial. Five palettes (Amber Ember, Golden Dusk, Copper Glow, Solar Flare, Candlelight), digital or analog time, and discrete text size — all in the system editor.

Ambient mode freezes a muted still with a readable clock. No account, no ads, no companion required.

Made by GeoKing · Privacy: https://arthur.geoking.fr/privacy.html
""",
        "full_fr": """Genart Fireflies est un cadran Wear OS pensé pour la batterie, à partir d’art génératif.

Des étincelles chaudes dérivent sur un cadran crépuscule. Cinq palettes (Ambre, Crépuscule doré, Lueur cuivrée, Éclat solaire, Bougie), heure numérique ou analogique, et taille de texte discrète — tout dans l’éditeur système.

Le mode ambient fige une image atténuée avec une heure lisible. Pas de compte, pas de pub, pas de compagnon requis.

Par GeoKing · Confidentialité : https://arthur.geoking.fr/privacy.html
""",
        "bg": (22, 12, 6),
        "accent": (251, 191, 36),
    },
    "silk": {
        "package": "fr.geoking.face.silk",
        "title_en": "Genart Silk",
        "title_fr": "Genart Silk",
        "short_en": "Soft silk-fold genart dial for Wear OS",
        "short_fr": "Cadran genart soie, doux, pour Wear OS",
        "full_en": """Genart Silk is a battery-first Wear OS watch face built from generative art.

Soft silk folds drift across a calm dial. Five palettes (Soft Violet, Rose Dusk, Slate, Midnight Silk, Champagne), digital or analog time, and discrete text size — all in the system editor.

Ambient mode freezes a muted still with a readable clock. No account, no ads, no companion required.

Made by GeoKing · Privacy: https://arthur.geoking.fr/privacy.html
""",
        "full_fr": """Genart Silk est un cadran Wear OS pensé pour la batterie, à partir d’art génératif.

Des plis de soie glissent sur un cadran calme. Cinq palettes (Violet doux, Crépuscule rose, Ardoise, Soie de minuit, Champagne), heure numérique ou analogique, et taille de texte discrète — tout dans l’éditeur système.

Le mode ambient fige une image atténuée avec une heure lisible. Pas de compte, pas de pub, pas de compagnon requis.

Par GeoKing · Confidentialité : https://arthur.geoking.fr/privacy.html
""",
        "bg": (18, 12, 22),
        "accent": (249, 168, 212),
    },
    "seasons": {
        "package": "fr.geoking.face.seasons",
        "title_en": "Genart Seasons",
        "title_fr": "Genart Seasons",
        "short_en": "Spring, autumn, winter genart dial for Wear OS",
        "short_fr": "Cadran genart saisons pour Wear OS",
        "full_en": """Genart Seasons is a battery-first Wear OS watch face built from generative art.

Rotate Spring, Summer, Autumn, and Winter washes on the dial. Choose digital or analog via presets, read a compact weather strip, and pin an info complication — all in the system editor.

Ambient mode freezes a muted still with a readable clock. No account, no ads, no companion required.

Made by GeoKing · Privacy: https://arthur.geoking.fr/privacy.html
""",
        "full_fr": """Genart Seasons est un cadran Wear OS pensé pour la batterie, à partir d’art génératif.

Alternez printemps, été, automne et hiver sur le cadran. Choisissez numérique ou analogique via les préréglages, lisez la météo, et épinglez une complication Infos — tout dans l’éditeur système.

Le mode ambient fige une image atténuée avec une heure lisible. Pas de compte, pas de pub, pas de compagnon requis.

Par GeoKing · Confidentialité : https://arthur.geoking.fr/privacy.html
""",
        "bg": (12, 28, 18),
        "accent": (134, 239, 172),
    },
    "futurist": {
        "package": "fr.geoking.face.futurist",
        "title_en": "Genart Futurist",
        "title_fr": "Genart Futurist",
        "short_en": "Sci-fi lattice genart dial for Wear OS",
        "short_fr": "Cadran genart futuriste pour Wear OS",
        "full_en": """Genart Futurist is a battery-first Wear OS watch face built from generative art.

Sci-fi lattices and plasma glows drift across the dial. Three backgrounds (Lit Lattice, Plasma Nova, Superdrive) with colors matched to the art, readable as hour blocks plus minute and second bars. Palette defaults to Theme (match the background) and also offers Ice, Violet, Gold and Silver. A Format option switches Blocks or Digital time.

Ambient mode freezes a muted still with a readable clock. No account, no ads, no companion required.

Made by GeoKing · Privacy: https://arthur.geoking.fr/privacy.html
""",
        "full_fr": """Genart Futurist est un cadran Wear OS pensé pour la batterie, à partir d’art génératif.

Des grilles sci-fi et des plasmas dérivent sur le cadran. Trois fonds (Grille lumineuse, Plasma nova, Superdrive), avec des couleurs accordées à l’art, lisibles en blocs d’heures et barres de minutes et secondes. La palette suit le Thème du fond par défaut, avec aussi Glace, Violet, Or et Argent. L’option Format bascule entre Blocs et Numérique.

Le mode ambient fige une image atténuée avec une heure lisible. Pas de compte, pas de pub, pas de compagnon requis.

Par GeoKing · Confidentialité : https://arthur.geoking.fr/privacy.html
""",
        "bg": (6, 10, 22),
        "accent": (94, 234, 212),
    },
}


def _font(size: int) -> ImageFont.ImageFont:
    for path in (
        "/System/Library/Fonts/Supplemental/Arial Bold.ttf",
        "/System/Library/Fonts/Supplemental/Arial.ttf",
        "/Library/Fonts/Arial.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    ):
        if Path(path).is_file():
            return ImageFont.truetype(path, size=size)
    return ImageFont.load_default()


def to_rgb(im: Image.Image, bg: tuple[int, int, int] = (0, 0, 0)) -> Image.Image:
    if im.mode == "RGB":
        return im
    if im.mode == "RGBA":
        base = Image.new("RGB", im.size, bg)
        base.paste(im, mask=im.getchannel("A"))
        return base
    return im.convert("RGB")


def scale_square(im: Image.Image, side: int) -> Image.Image:
    if im.size == (side, side):
        return im
    return im.resize((side, side), Image.Resampling.LANCZOS)


def load_shot(slug: str, name: str) -> Image.Image:
    path = ROOT / "screenshots" / "watchfaces" / slug / name
    if not path.is_file():
        raise FileNotFoundError(path)
    return Image.open(path)


def write_wear_screenshots(slug: str, bg: tuple[int, int, int]) -> list[Path]:
    """Build WO-G5 screen shots (≥384, 1:1, opaque) for en + fr."""
    sources = [
        ("01_interactive.png", "interactive.png"),
        ("02_ambient.png", "ambient.png"),
        ("03_motion_a.png", "frames/02.png"),
        ("04_motion_b.png", "frames/05.png"),
    ]
    written: list[Path] = []
    for lang in ("en", "fr"):
        out_dir = ROOT / "screenshots" / "watchfaces" / slug / "wear" / "screen" / lang
        if out_dir.exists():
            shutil.rmtree(out_dir)
        out_dir.mkdir(parents=True, exist_ok=True)
        for dest_name, src_name in sources:
            im = to_rgb(load_shot(slug, src_name), bg=bg)
            # Prefer 450 (native) — already ≥384; upscale if somehow smaller.
            side = max(450, min(im.size))
            if min(im.size) < 384:
                side = 450
            im = scale_square(im, side)
            dest = out_dir / dest_name
            im.save(dest, format="PNG", optimize=True)
            written.append(dest)
    return written


def write_icon_512(slug: str, meta: dict[str, object]) -> Path:
    """Play listing / launcher icon (512×512 RGB) from interactive still."""
    bg = meta["bg"]  # type: ignore[assignment]
    out = ROOT / "playstore" / "watchfaces" / slug / "icon-512.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    dial = to_rgb(load_shot(slug, "interactive.png"), bg=bg)  # type: ignore[arg-type]
    dial = scale_square(dial, 512)
    dial.save(out, format="PNG", optimize=True)
    # Keep screenshots/logo.png in sync when missing (matches older faces)
    logo = ROOT / "screenshots" / "watchfaces" / slug / "logo.png"
    if not logo.is_file():
        logo.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(out, logo)
    return out


def write_feature_graphic(slug: str, meta: dict[str, object]) -> Path:
    bg = meta["bg"]  # type: ignore[assignment]
    accent = meta["accent"]  # type: ignore[assignment]
    title = str(meta["title_en"])
    out = ROOT / "playstore" / "watchfaces" / slug / "feature-graphic.png"
    out.parent.mkdir(parents=True, exist_ok=True)

    canvas = Image.new("RGB", (1024, 500), bg)
    draw = ImageDraw.Draw(canvas)

    # Soft radial wash
    wash = Image.new("RGBA", (1024, 500), (0, 0, 0, 0))
    wdraw = ImageDraw.Draw(wash)
    cx, cy = 360, 250
    for r, a in ((280, 40), (200, 55), (140, 70)):
        color = (*accent, a)  # type: ignore[misc]
        wdraw.ellipse((cx - r, cy - r, cx + r, cy + r), fill=color)
    canvas = Image.alpha_composite(canvas.convert("RGBA"), wash).convert("RGB")
    draw = ImageDraw.Draw(canvas)

    dial = to_rgb(load_shot(slug, "interactive.png"), bg=bg)  # type: ignore[arg-type]
    dial = scale_square(dial, 380)
    # Circular crop
    mask = Image.new("L", dial.size, 0)
    ImageDraw.Draw(mask).ellipse((0, 0, dial.size[0] - 1, dial.size[1] - 1), fill=255)
    dial_rgba = dial.convert("RGBA")
    dial_rgba.putalpha(mask)
    canvas_rgba = canvas.convert("RGBA")
    ox, oy = 80, (500 - 380) // 2
    canvas_rgba.paste(dial_rgba, (ox, oy), dial_rgba)
    canvas = canvas_rgba.convert("RGB")
    draw = ImageDraw.Draw(canvas)

    font_title = _font(54)
    font_sub = _font(28)
    tx = 520
    draw.text((tx, 170), title, fill=(245, 245, 245), font=font_title)
    draw.text((tx, 250), "Wear OS watch face", fill=accent, font=font_sub)  # type: ignore[arg-type]
    draw.text((tx, 300), "GeoKing", fill=(180, 180, 190), font=font_sub)

    canvas.save(out, format="PNG", optimize=True)
    return out


def write_listing_pack(slug: str, meta: dict[str, object]) -> Path:
    base = ROOT / "doc" / "playstore" / "watchfaces" / slug / "listings" / VERSION
    existing_manifest: dict[str, object] = {}
    existing_manifest_path = base / "manifest.json"
    if existing_manifest_path.is_file():
        try:
            existing_manifest = json.loads(
                existing_manifest_path.read_text(encoding="utf-8")
            )
        except Exception:
            existing_manifest = {}
    if base.exists():
        shutil.rmtree(base)
    locales = {
        "en-US": {
            "title": str(meta["title_en"]),
            "short_description": str(meta["short_en"]),
            "full_description": str(meta["full_en"]).strip() + "\n",
            "lang": "en",
        },
        "fr-FR": {
            "title": str(meta["title_fr"]),
            "short_description": str(meta["short_fr"]),
            "full_description": str(meta["full_fr"]).strip() + "\n",
            "lang": "fr",
        },
    }
    locale_manifest = []
    for play_locale, texts in locales.items():
        loc_dir = base / play_locale
        img_wear = loc_dir / "images" / "wearOsScreenshots"
        img_wear.mkdir(parents=True, exist_ok=True)
        (loc_dir / "title.txt").write_text(texts["title"] + "\n", encoding="utf-8")
        (loc_dir / "short_description.txt").write_text(
            texts["short_description"] + "\n", encoding="utf-8"
        )
        (loc_dir / "full_description.txt").write_text(
            texts["full_description"], encoding="utf-8"
        )
        src_dir = (
            ROOT
            / "screenshots"
            / "watchfaces"
            / slug
            / "wear"
            / "screen"
            / texts["lang"]
        )
        count = 0
        for src in sorted(src_dir.glob("*.png")):
            shutil.copy2(src, img_wear / src.name)
            count += 1
        locale_manifest.append(
            {
                "lang": texts["lang"],
                "playLocale": play_locale,
                "wearScreenshots": count,
                "phoneScreenshots": 0,
            }
        )

    # Also stage icon + feature graphic next to pack for the publisher script
    assets = base / "_assets"
    assets.mkdir(parents=True, exist_ok=True)
    icon_src = ROOT / "playstore" / "watchfaces" / slug / "icon-512.png"
    fg_src = ROOT / "playstore" / "watchfaces" / slug / "feature-graphic.png"
    shutil.copy2(icon_src, assets / "icon-512.png")
    shutil.copy2(fg_src, assets / "feature-graphic.png")

    manifest = {
        "package": meta["package"],
        "version": VERSION,
        "slug": slug,
        "locales": locale_manifest,
        "icon": str(assets.relative_to(ROOT) / "icon-512.png"),
        "featureGraphic": str(assets.relative_to(ROOT) / "feature-graphic.png"),
    }
    for key in ("playConsole", "playStore", "release"):
        if key in existing_manifest and key not in manifest:
            manifest[key] = existing_manifest[key]
    (base / "manifest.json").write_text(
        json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
    )
    return base


def generate_one(slug: str) -> None:
    meta = FACES[slug]
    bg = meta["bg"]  # type: ignore[assignment]
    print(f"→ {slug} ({meta['package']})")
    shots = write_wear_screenshots(slug, bg)  # type: ignore[arg-type]
    print(f"  wear screenshots: {len(shots)}")
    icon = write_icon_512(slug, meta)
    print(f"  icon: {icon.relative_to(ROOT)}")
    fg = write_feature_graphic(slug, meta)
    print(f"  feature graphic: {fg.relative_to(ROOT)}")
    pack = write_listing_pack(slug, meta)
    print(f"  listing pack: {pack.relative_to(ROOT)}")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--slug", choices=sorted(FACES), help="Single face (default: all)")
    args = parser.parse_args()
    slugs = [args.slug] if args.slug else list(FACES)
    for slug in slugs:
        generate_one(slug)
    print("✅ watchface listing assets ready")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
