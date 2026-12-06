#!/usr/bin/env python3
"""Render editor preview icons for the non-palette WFF options of each face.

The companion phone editor shows a ListOption's `icon` as its preview; without
one it falls back to a gray circle. For each face this writes, into
watchfaces/face-<slug>/src/main/res/drawable-nodpi/ :

  prev_pos_{0..4}.png       time position  (top / upper / center / lower / bottom)
  prev_display_{0,1}.png    digital / analog
  prev_type_{0,1,2}.png     type size      (compact / classic / bold)
  prev_font_{0..4}.png      time font      (device/light/medium/bold/condensed)

Each preview is the face's own palette-0 art (genart_thumb_0.png), dimmed, with
a mock clock drawn at the option's position / size / weight.

Usage: python3 watchfaces/scripts/option_previews.py [slug ...]
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
FACES = ROOT / "watchfaces"
HANDS = FACES / "wff" / "hands"
OUT_PX = 256
SS = 3  # supersampling
DIAL = 450.0  # WFF dial coordinate space

# Font candidates, first existing file wins. macOS (local dev) first, then the
# Linux packages used on CI (fonts-dejavu-core). If none exist, Pillow's built-in
# font is used so the script never fails on a missing system font.
SANS_CANDIDATES = [
    "/System/Library/Fonts/SFNS.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    "/usr/share/fonts/TTF/DejaVuSans.ttf",
]
CONDENSED_CANDIDATES = [
    "/System/Library/Fonts/Supplemental/Avenir Next Condensed.ttc",
    "/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed.ttf",
    "/usr/share/fonts/TTF/DejaVuSansCondensed.ttf",
]

POSITIONS = {0: 70, 1: 175, 2: 290, 3: 45, 4: 305}  # Preserve legacy position IDs 0..2
TYPES = {0: (72, 400), 1: (96, 700), 2: (112, 700)}  # size, weight
FONTS = {  # weight, condensed
    0: (400, False),
    1: (300, False),
    2: (500, False),
    3: (700, False),
    4: (600, True),
}
TIME = (10, 8)


def _first_existing(paths):
    for p in paths:
        if Path(p).exists():
            return p
    return None


def font(size_px, weight, condensed):
    path = _first_existing(CONDENSED_CANDIDATES if condensed else []) or _first_existing(SANS_CANDIDATES)
    if path is None:
        # Pillow >= 10.1 bundles a scalable default font.
        return ImageFont.load_default(size=size_px)
    f = ImageFont.truetype(path, size_px)
    try:
        # Variable fonts (SFNS) take weight; static fonts (DejaVu) raise and keep their default.
        f.set_variation_by_axes([100, 28, 400, weight])
    except Exception:
        pass
    return f


def base(thumb_path):
    n = OUT_PX * SS
    art = Image.open(thumb_path).convert("RGB").resize((n, n), Image.LANCZOS)
    art = Image.blend(art, Image.new("RGB", (n, n), (0, 0, 0)), 0.45)
    return art


# Bundled OFL fonts (shared, next to the engine). Option 5..8 previews.
FONT_DIR = ROOT / "genart-engine" / "fonts"
BUNDLED = {
    5: ("Inter.ttf", 600),
    6: ("SpaceGrotesk.ttf", 500),
    7: ("PlayfairDisplay.ttf", 600),
    8: ("JetBrainsMono.ttf", 500),
}


def bundled_font(option_id, size_px):
    ttf, weight = BUNDLED[option_id]
    f = ImageFont.truetype(str(FONT_DIR / ttf), size_px)
    axes = f.get_variation_axes()
    if axes:
        values = []
        for a in axes:
            name = a["name"].decode() if isinstance(a["name"], bytes) else a["name"]
            if name.lower() == "weight":
                values.append(max(a["minimum"], min(a["maximum"], weight)))
            elif name.lower().startswith("optical"):
                values.append(max(a["minimum"], min(a["maximum"], 28)))
            else:
                values.append(a["default"])
        f.set_variation_by_axes(values)
    return f


def draw_digital(img, y450, size450, weight, condensed, factory=None):
    k = img.width / DIAL
    d = ImageDraw.Draw(img)
    f = factory(int(size450 * k)) if factory else font(int(size450 * k), weight, condensed)
    box_h = 100 * k
    cy = (y450 * k) + box_h / 2
    d.text((img.width / 2, cy), "%02d:%02d" % TIME, font=f, fill=(255, 255, 255), anchor="mm")


def draw_analog(img):
    k = img.width / DIAL
    cx = cy = img.width / 2
    specs = [
        ("hand_hour.png", 215, 50, 0.5, 0.921, (TIME[0] % 12 + TIME[1] / 60) * 30),
        ("hand_minute.png", 217, 25, 0.5, 0.9, TIME[1] * 6),
    ]
    for name, x, y, px, py, angle in specs:
        h = Image.open(HANDS / name).convert("RGBA")
        w, hh = int(h.width * k), int(h.height * k)
        h = h.resize((w, hh), Image.LANCZOS)
        # Place hand so its pivot sits on the dial centre, then rotate about it.
        layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
        layer.paste(h, (int(cx - px * w), int(cy - py * hh)), h)
        layer = layer.rotate(-angle, center=(cx, cy), resample=Image.BICUBIC)
        img.paste(layer, (0, 0), layer)
    d = ImageDraw.Draw(img)
    r = 6 * k
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(255, 255, 255))


def finish(img, path):
    n = OUT_PX
    img = img.resize((n, n), Image.LANCZOS).convert("RGBA")
    mask = Image.new("L", (n * 4, n * 4), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, n * 4 - 1, n * 4 - 1), fill=255)
    img.putalpha(mask.resize((n, n), Image.LANCZOS))
    img.save(path, optimize=True)


def render_face(face_dir):
    res = face_dir / "src/main/res/drawable-nodpi"
    thumb = res / "genart_thumb_0.png"
    if not thumb.exists():
        print(f"skip {face_dir.name}: no genart_thumb_0.png")
        return
    classic = TYPES[1]
    for i, y in POSITIONS.items():
        img = base(thumb)
        draw_digital(img, y, classic[0], classic[1], False)
        finish(img, res / f"prev_pos_{i}.png")
    img = base(thumb)
    draw_digital(img, POSITIONS[2], classic[0], classic[1], False)
    finish(img, res / "prev_display_0.png")
    img = base(thumb)
    draw_analog(img)
    finish(img, res / "prev_display_1.png")
    for i, (size, weight) in TYPES.items():
        img = base(thumb)
        draw_digital(img, POSITIONS[2], size, weight, False)
        finish(img, res / f"prev_type_{i}.png")
    for i, (weight, cond) in FONTS.items():
        img = base(thumb)
        draw_digital(img, POSITIONS[2], classic[0], weight, cond)
        finish(img, res / f"prev_font_{i}.png")
    for i in BUNDLED:
        img = base(thumb)
        draw_digital(img, POSITIONS[1], classic[0], 0, False,
                     factory=lambda px, i=i: bundled_font(i, px))
        finish(img, res / f"prev_font_{i}.png")
    print(f"OK {face_dir.name}: {15 + len(BUNDLED)} option previews")


def main():
    slugs = sys.argv[1:]
    faces = sorted(p for p in FACES.glob("face-*") if p.is_dir())
    for f in faces:
        if slugs and f.name.removeprefix("face-") not in slugs:
            continue
        if (f / ".hand-authored").exists():
            print(f"SKIP {f.name} (hand-authored)")
            continue
        render_face(f)


if __name__ == "__main__":
    main()
