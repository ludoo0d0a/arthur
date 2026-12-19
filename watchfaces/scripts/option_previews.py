#!/usr/bin/env python3
"""Render round, screenshot-like WFF option previews from face XML and artwork.

Common faces get position, time format, display, type, font, palette, clock
color and flavor previews; the hand-authored Futurist face gets background
previews. Flavors use their XML configuration IDs, e.g.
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

POSITIONS = {0: 55, 1: 175, 2: 275, 3: 35, 4: 295}  # TimeText y (box height 100); preserve IDs 0..2
TYPES = {0: 72, 1: 96, 2: 112}  # BitmapFont size per typeScale
BOLD_POSITIONS = {0: 45, 1: 165, 2: 265, 3: 25, 4: 285}
TIME = (10, 8)

# Bundled OFL fonts (shared, next to the engine). clockFont option 0..4.
FONT_DIR = ROOT / "genart-engine" / "fonts"
BUNDLED = {
    0: ("Inter.ttf", 600),
    1: ("SpaceGrotesk.ttf", 500),
    2: ("PlayfairDisplay.ttf", 600),
    3: ("JetBrainsMono.ttf", 500),
    4: ("BebasNeue.ttf", 400),
}
DEFAULT_FONT = 0


def font(size_px, weight, condensed=False):
    """Fallback Inter for AM/PM subtitles on previews."""
    return bundled_font(DEFAULT_FONT, size_px)


def base(thumb_path, dim=0.45):
    n = OUT_PX * SS
    with Image.open(thumb_path) as source:
        art = source.convert("RGB").resize((n, n), Image.LANCZOS)
    return Image.blend(art, Image.new("RGB", (n, n), (0, 0, 0)), dim)


def bundled_font(option_id, size_px):
    ttf, weight = BUNDLED[option_id]
    f = ImageFont.truetype(str(FONT_DIR / ttf), size_px)
    try:
        axes = f.get_variation_axes()
    except OSError:
        axes = None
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


def draw_digital(img, y450, size450, factory=None, color=(255, 255, 255),
                 text=None, subtext=None):
    k = img.width / DIAL
    d = ImageDraw.Draw(img)
    f = factory(int(size450 * k)) if factory else bundled_font(DEFAULT_FONT, int(size450 * k))
    box_h = (120 if size450 >= 112 else 100) * k
    cy = (y450 * k) + box_h / 2
    d.text((img.width / 2, cy), text or ("%02d:%02d" % TIME), font=f, fill=color, anchor="mm")
    if subtext:
        sf = font(int(30 * k), 600)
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


def render_color_circle(color, path):
    """Round swatch used by the clock-color picker (legacy ColorOption icons)."""
    n = OUT_PX * SS
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    draw.ellipse((0, 0, n - 1, n - 1), fill=(16, 16, 20, 255))
    pad = int(n * 0.10)
    draw.ellipse((pad, pad, n - pad - 1, n - pad - 1), fill=color + (255,))
    ring = (255, 255, 255, 160) if sum(color) < 620 else (255, 255, 255, 90)
    draw.ellipse((pad, pad, n - pad - 1, n - pad - 1), outline=ring, width=max(4, n // 48))
    finish(img, path)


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
        size = TYPES[type_id]
        pos = int(config.get("timePosition", "1"))
        y = BOLD_POSITIONS[pos] if type_id == 2 else POSITIONS[pos]
        draw_digital(img, y, size, factory=lambda px, i=font_id: bundled_font(i, px),
                     color=clock_color[0])
    return img



def render_common_options(res, xml):
    user = xml.find("UserConfigurations")
    colors = {option.get("id"): [rgb(c) for c in option.get("colors").split()]
              for option in user.findall("./ColorConfiguration[@id='clockColor']/ColorOption")}
    for option in user.findall("./ListConfiguration[@id='palette']/ListOption"):
        option_id = option.get("id")
        finish(common_snapshot(res, {"palette": option_id}, colors),
               res / f"prev_palette_{option_id}.png")
    for option_id, palette in colors.items():
        render_color_circle(palette[0], res / f"prev_clock_color_{option_id}.png")
    for flavor in user.findall("./Flavors/Flavor"):
        config = {c.get("id"): c.get("optionId") for c in flavor.findall("Configuration")}
        finish(common_snapshot(res, config, colors), res / f"prev_{flavor.get('id')}.png")


def rgba(wff_color):
    """Return Pillow RGBA from a WFF #AARRGGBB color."""
    value = wff_color.lstrip("#")
    if len(value) == 6:
        value = "FF" + value
    a, r, g, b = (int(value[i:i + 2], 16) for i in (0, 2, 4, 6))
    return (r, g, b, a)


def futurist_hud(xml, background, palette="0"):
    configs = xml.findall("./Scene/ListConfiguration[@id='background']")
    option = configs[1].find(f"./ListOption[@id='{background}']")
    theme = option.find("Group")
    veil = theme.find("./Group/PartDraw/Rectangle/Fill").get("color")
    if palette == "0":
        group = theme.findall("Group")[1]
    else:
        palettes = xml.find("./Scene/ListConfiguration[@id='palette']")
        group = palettes.find(f"./ListOption[@id='{palette}']/Group")
    fills = [el.get("color") for el in group.findall("./PartDraw/RoundRectangle/Fill")]
    strokes = [el.get("color") for el in group.findall("./PartDraw/RoundRectangle/Stroke")]
    return {
        "veil": rgba(veil),
        "idle_fill": rgba(fills[0]),
        "halo": rgba(fills[1]),
        "active": rgba(fills[2]),
        "seconds": rgba(fills[-1]),
        "idle_stroke": rgba(strokes[0]),
        "active_stroke": rgba(strokes[1]),
    }


def futurist_snapshot(res, xml, background, digital=False, palette="0"):
    # Compact HUD: 36px hour tiles, minutes above seconds. Theme palette follows the background.
    hud = futurist_hud(xml, background, palette)
    veil_alpha = hud["veil"][3] / 255
    img = base(res / f"genart_thumb_{background}.png", dim=veil_alpha).convert("RGBA")
    k = img.width / DIAL

    def box(x, y, w, h):
        return (round(x * k), round(y * k), round((x + w) * k) - 1, round((y + h) * k) - 1)

    def tile(x, y, w, h, radius, fill, stroke=None, halo=None):
        layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
        draw = ImageDraw.Draw(layer)
        if halo:
            pad = 4
            draw.rounded_rectangle(box(x - pad, y - pad, w + pad * 2, h + pad * 2),
                                   radius=max(1, round((radius + pad) * k)), fill=halo)
        draw.rounded_rectangle(box(x, y, w, h), radius=max(1, round(radius * k)), fill=fill)
        if stroke:
            draw.rounded_rectangle(box(x, y, w, h), radius=max(1, round(radius * k)),
                                   outline=stroke, width=max(1, round(1.5 * k)))
        img.alpha_composite(layer)

    tile_size, gap, x0, y0 = 36, 14, 82, 102
    for i in range(12):
        x = x0 + (i % 6) * (tile_size + gap)
        y = y0 + (i // 6) * (tile_size + gap)
        if i < TIME[0]:
            tile(x, y, tile_size, tile_size, 7, hud["active"], hud["active_stroke"], hud["halo"])
        else:
            tile(x, y, tile_size, tile_size, 7, hud["idle_fill"], hud["idle_stroke"])

    bar_x, bar_w, bar_h, min_y, sec_y, min_w, min_gap = 85, 280, 11, 214, 236, 40, 8
    for i in range(6):
        x = bar_x + i * (min_w + min_gap)
        tile(x, min_y, min_w, bar_h, 5, hud["idle_fill"], hud["idle_stroke"])
        fraction = max(0, min(1, (TIME[1] - 10 * i) / 10))
        if fraction:
            tile(x, min_y, min_w * fraction, bar_h, 5, hud["active"])
    tile(bar_x, sec_y, bar_w, bar_h, 5, hud["idle_fill"], hud["idle_stroke"])
    tile(bar_x, sec_y, 1, bar_h, 5, hud["seconds"])  # 00 seconds in the preview
    img = img.convert("RGB")
    if digital:
        draw = ImageDraw.Draw(img)
        face = bundled_font(3, max(1, round(36 * k)))
        draw.text((img.width / 2, (308 + 28) * k), "%02d:%02d" % TIME,
                  font=face, fill=hud["active_stroke"][:3], anchor="mm")
    return img


def render_futurist(face_dir, xml):
    res = face_dir / "src/main/res/drawable-nodpi"
    user = xml.find("UserConfigurations")
    for option in user.findall("./ListConfiguration[@id='background']/ListOption"):
        option_id = option.get("id")
        finish(futurist_snapshot(res, xml, option_id), res / f"prev_background_{option_id}.png")
    for option in user.findall("./ListConfiguration[@id='palette']/ListOption"):
        option_id = option.get("id")
        finish(
            futurist_snapshot(res, xml, "0", palette=option_id),
            res / f"prev_palette_{option_id}.png",
        )
    for option in user.findall("./ListConfiguration[@id='format']/ListOption"):
        option_id = option.get("id")
        finish(
            futurist_snapshot(res, xml, "0", digital=(option_id == "1")),
            res / f"prev_format_{option_id}.png",
        )
    print(f"OK {face_dir.name}: background, palette and format previews")


def render_face(face_dir):
    res = face_dir / "src/main/res/drawable-nodpi"
    thumb = res / "genart_thumb_0.png"
    if not thumb.exists():
        print(f"skip {face_dir.name}: no genart_thumb_0.png")
        return
    classic = TYPES[1]
    for i, y in POSITIONS.items():
        img = base(thumb)
        draw_digital(img, y, classic)
        finish(img, res / f"prev_pos_{i}.png")
    # Same instant in both notations so 12h vs 24h is obvious in the editor.
    for option_id, label in {0: "15:38", 1: "3:38pm", 2: "15:38"}.items():
        img = base(thumb)
        draw_digital(img, POSITIONS[1], classic, text=label)
        finish(img, res / f"prev_time_format_{option_id}.png")
    img = base(thumb)
    draw_digital(img, POSITIONS[1], classic)
    finish(img, res / "prev_display_0.png")
    img = base(thumb)
    draw_analog(img)
    finish(img, res / "prev_display_1.png")
    for i, size in TYPES.items():
        img = base(thumb)
        y = BOLD_POSITIONS[1] if i == 2 else POSITIONS[1]
        draw_digital(img, y, size)
        finish(img, res / f"prev_type_{i}.png")
    for i in BUNDLED:
        img = base(thumb)
        draw_digital(img, POSITIONS[1], classic,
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
