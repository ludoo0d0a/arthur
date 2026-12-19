#!/usr/bin/env python3
"""Render round, screenshot-like WFF option previews from face XML and artwork.

Common faces get position, time format, display, type, font, palette, clock
color and flavor previews; the hand-authored Futurist face gets background and
color previews. Flavors use their XML configuration IDs, e.g.
prev_flavor_digital.png. The snapshot time is 10:08:00. Weather/complications
are live data and omitted.

Usage: python3 watchfaces/scripts/option_previews.py [slug ...]
"""
import sys
import xml.etree.ElementTree as ET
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
    "/usr/share/fonts/truetype/liberation/LiberationSansNarrow-Regular.ttf",
]

POSITIONS = {0: 55, 1: 175, 2: 275, 3: 35, 4: 295}  # TimeText y (box height 100); preserve IDs 0..2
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
    # Inter's bundled variable font gives light/medium/bold distinct weights on
    # machines without the Android device fonts used by the actual watch.
    inter = ROOT / "genart-engine" / "fonts" / "Inter.ttf"
    if not condensed and inter.exists():
        f = ImageFont.truetype(str(inter), size_px)
        axes = f.get_variation_axes()
        values = []
        for axis in axes:
            name = axis["name"].decode() if isinstance(axis["name"], bytes) else axis["name"]
            value = weight if name.lower() == "weight" else axis["default"]
            values.append(max(axis["minimum"], min(axis["maximum"], value)))
        f.set_variation_by_axes(values)
        return f
    bold = ["/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
            "/usr/share/fonts/TTF/DejaVuSans-Bold.ttf"]
    path = (_first_existing(CONDENSED_CANDIDATES if condensed else [])
            or _first_existing(bold if weight >= 700 else [])
            or _first_existing(SANS_CANDIDATES))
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


def base(thumb_path, dim=0.45):
    n = OUT_PX * SS
    with Image.open(thumb_path) as source:
        art = source.convert("RGB").resize((n, n), Image.LANCZOS)
    return Image.blend(art, Image.new("RGB", (n, n), (0, 0, 0)), dim)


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


def draw_digital(img, y450, size450, weight, condensed, factory=None, color=(255, 255, 255),
                 text=None, subtext=None):
    k = img.width / DIAL
    d = ImageDraw.Draw(img)
    f = factory(int(size450 * k)) if factory else font(int(size450 * k), weight, condensed)
    box_h = 100 * k
    cy = (y450 * k) + box_h / 2
    d.text((img.width / 2, cy), text or ("%02d:%02d" % TIME), font=f, fill=color, anchor="mm")
    if subtext:
        sf = font(int(30 * k), 600, False)
        d.text((img.width / 2, cy + 54 * k), subtext, font=sf, fill=color, anchor="mm")


def draw_analog(img, color=(255, 255, 255), second=False):
    k = img.width / DIAL
    cx = cy = img.width / 2
    specs = [
        ("hand_hour.png", 215, 50, 0.5, 0.921, (TIME[0] % 12 + TIME[1] / 60) * 30),
        ("hand_minute.png", 217, 25, 0.5, 0.9, TIME[1] * 6),
    ]
    if second:
        specs.append(("hand_second.png", 221, 15, 0.5, 0.857, 0))
    for name, x, y, px, py, angle in specs:
        h = Image.open(HANDS / name).convert("RGBA")
        if color != (255, 255, 255):
            tint = Image.new("RGBA", h.size, color + (0,))
            tint.putalpha(h.getchannel("A"))
            h = tint
        w, hh = int(h.width * k), int(h.height * k)
        h = h.resize((w, hh), Image.LANCZOS)
        # Place hand so its pivot sits on the dial centre, then rotate about it.
        layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
        layer.paste(h, (int(cx - px * w), int(cy - py * hh)), h)
        layer = layer.rotate(-angle, center=(cx, cy), resample=Image.BICUBIC)
        img.paste(layer, (0, 0), layer)
    d = ImageDraw.Draw(img)
    r = 6 * k
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=color)


def finish(img, path):
    n = OUT_PX
    img = img.resize((n, n), Image.LANCZOS).convert("RGBA")
    mask = Image.new("L", (n * 4, n * 4), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, n * 4 - 1, n * 4 - 1), fill=255)
    img.putalpha(mask.resize((n, n), Image.LANCZOS))
    img.save(path, optimize=True)


def rgb(wff_color):
    """WFF uses #AARRGGBB rather than Pillow's #RRGGBBAA."""
    value = wff_color.lstrip("#")[-6:]
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4))


def common_snapshot(res, config, colors):
    """Approximate the interactive scene, including defaults omitted by flavors."""
    palette = config.get("palette", "0")
    img = base(res / f"genart_thumb_{palette}.png", dim=0)
    clock_color = colors[config.get("clockColor", "0")]
    if config.get("displayStyle", "0") == "1":
        draw_analog(img, clock_color[2], second=True)
    else:
        font_id = int(config.get("clockFont", "0"))
        type_id = int(config.get("typeScale", "1"))
        size, _ = TYPES[type_id]
        if font_id in BUNDLED:
            # Bitmap fonts have a fixed 96-unit size in the WFF scene.
            draw_digital(img, POSITIONS[int(config.get("timePosition", "1"))],
                         96, 400, False, factory=lambda px: bundled_font(font_id, px),
                         color=clock_color[0])
        else:
            weight, condensed = FONTS[font_id]
            draw_digital(img, POSITIONS[int(config.get("timePosition", "1"))],
                         size, weight, condensed, color=clock_color[0])
    return img


def render_common_options(res, xml):
    user = xml.find("UserConfigurations")
    colors = {option.get("id"): [rgb(c) for c in option.get("colors").split()]
              for option in user.findall("./ColorConfiguration[@id='clockColor']/ColorOption")}
    for option in user.findall("./ListConfiguration[@id='palette']/ListOption"):
        option_id = option.get("id")
        finish(common_snapshot(res, {"palette": option_id}, colors),
               res / f"prev_palette_{option_id}.png")
    for option_id in colors:
        finish(common_snapshot(res, {"clockColor": option_id}, colors),
               res / f"prev_clock_color_{option_id}.png")
    for flavor in user.findall("./Flavors/Flavor"):
        config = {c.get("id"): c.get("optionId") for c in flavor.findall("Configuration")}
        finish(common_snapshot(res, config, colors), res / f"prev_{flavor.get('id')}.png")


def futurist_snapshot(res, xml, background, color_id):
    # Futurist uses a 40% black overlay and block/hour and bar/minute geometry.
    # Read the colors from its hand-authored scene, not the old preview icons.
    option = xml.find(f"./Scene/ListConfiguration[@id='colors']/ListOption[@id='{color_id}']")
    parts = option.findall("./Group/PartDraw")
    dark = rgb(parts[0].find("./Rectangle/Fill").get("color"))
    active = rgb(parts[1].find("./Rectangle/Fill").get("color"))
    seconds = rgb(parts[25].find("./Rectangle/Fill").get("color"))
    img = base(res / f"genart_thumb_{background}.png", dim=0.4)
    draw = ImageDraw.Draw(img)
    k = img.width / DIAL

    def rect(x, y, w, h, fill):
        draw.rectangle((round(x * k), round(y * k), round((x + w) * k) - 1,
                        round((y + h) * k) - 1), fill=fill)

    for i in range(12):
        rect(50 + (i % 6) * 60, 90 + (i // 6) * 60, 50, 50,
             active if i < TIME[0] else dark)
    rect(75, 250, 300, 16, dark)
    rect(75, 250, 1, 16, seconds)  # 00 seconds in the preview
    for i in range(6):
        x = 75 + i * 51
        rect(x, 300, 44, 14, dark)
        fraction = max(0, min(1, (TIME[1] - 10 * i) / 10))
        if fraction:
            rect(x, 300, 44 * fraction, 14, active)
    return img


def render_futurist(face_dir, xml):
    res = face_dir / "src/main/res/drawable-nodpi"
    user = xml.find("UserConfigurations")
    for option in user.findall("./ListConfiguration[@id='background']/ListOption"):
        option_id = option.get("id")
        finish(futurist_snapshot(res, xml, option_id, "0"), res / f"prev_background_{option_id}.png")
    for option in user.findall("./ListConfiguration[@id='colors']/ListOption"):
        option_id = option.get("id")
        finish(futurist_snapshot(res, xml, "0", option_id), res / f"prev_color_{option_id}.png")
    print(f"OK {face_dir.name}: background and color previews")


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
    # Same instant in both notations so 12h vs 24h is obvious in the editor.
    for option_id, (label, sublabel) in {0: ("15:38", None), 1: ("3:38pm", None), 2: ("15:38", None)}.items():
        img = base(thumb)
        draw_digital(img, POSITIONS[1], classic[0], classic[1], False, text=label, subtext=sublabel)
        finish(img, res / f"prev_time_format_{option_id}.png")
    img = base(thumb)
    draw_digital(img, POSITIONS[1], classic[0], classic[1], False)
    finish(img, res / "prev_display_0.png")
    img = base(thumb)
    draw_analog(img)
    finish(img, res / "prev_display_1.png")
    for i, (size, weight) in TYPES.items():
        img = base(thumb)
        draw_digital(img, POSITIONS[1], size, weight, False)
        finish(img, res / f"prev_type_{i}.png")
    for i, (weight, cond) in FONTS.items():
        img = base(thumb)
        draw_digital(img, POSITIONS[1], classic[0], weight, cond)
        finish(img, res / f"prev_font_{i}.png")
    for i in BUNDLED:
        img = base(thumb)
        draw_digital(img, POSITIONS[1], classic[0], 0, False,
                     factory=lambda px, i=i: bundled_font(i, px))
        finish(img, res / f"prev_font_{i}.png")
    xml = ET.parse(face_dir / "src/main/res/raw/watchface.xml").getroot()
    render_common_options(res, xml)
    print(f"OK {face_dir.name}: list, palette, clock color and flavor previews")


def main():
    slugs = sys.argv[1:]
    faces = sorted(p for p in FACES.glob("face-*") if p.is_dir())
    for f in faces:
        if slugs and f.name.removeprefix("face-") not in slugs:
            continue
        if f.name == "face-futurist":
            xml = ET.parse(f / "src/main/res/raw/watchface.xml").getroot()
            render_futurist(f, xml)
        elif (f / ".hand-authored").exists():
            print(f"SKIP {f.name} (unsupported hand-authored face)")
        else:
            render_face(f)


if __name__ == "__main__":
    main()
