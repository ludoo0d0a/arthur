#!/usr/bin/env python3
"""Bake free OFL fonts into WFF BitmapFont glyph sets and wire them into the WFF XML.

WFF cannot load a TTF at runtime. Each font in BITMAP_FONTS is rasterised here into
one PNG per glyph the digital clock needs (0-9 and ':') and referenced from a
`<BitmapFont name="bf_<slug>">` block. Each face embeds its own glyph PNGs in
`drawable-nodpi/`, the same way it already embeds its hand images.

Shared fonts live in genart-engine/fonts/ (next to the engine). Per face this writes:
  watchfaces/face-<slug>/src/main/res/drawable-nodpi/bf_<font>_<glyph>.png

And patches, idempotently between marker comments:
  watchfaces/wff/watchface.template.xml
  watchfaces/wff/watchface.seasons.template.xml
  watchfaces/face-*/src/main/res/raw/watchface.xml
  watchfaces/face-*/src/main/res/values/strings.xml   (cfg_clock_font_* labels)

Glyphs are baked white; WFF tints them with TimeText `color`. Digits share one cell
width (tabular) and one baseline so the time does not jitter as it changes.

Usage: python3 watchfaces/scripts/bitmap_fonts.py
"""
import math
import re
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
FONT_DIR = ROOT / "genart-engine" / "fonts"
FACES = ROOT / "watchfaces"
TEMPLATES = [
    FACES / "wff" / "watchface.template.xml",
    FACES / "wff" / "watchface.seasons.template.xml",
]

# Dial px. Matches the WFF `size` of the classic type scale (96).
EM = 96
DIGIT_SIZE_ATTR = EM

# slug, clockFont optionId, TTF file, weight, strings key, label
BITMAP_FONTS = [
    ("inter", 5, "Inter.ttf", 600, "cfg_clock_font_inter", "Inter"),
    ("space", 6, "SpaceGrotesk.ttf", 500, "cfg_clock_font_space", "Space Grotesk"),
    ("playfair", 7, "PlayfairDisplay.ttf", 600, "cfg_clock_font_playfair", "Playfair Display"),
    ("jetbrains", 8, "JetBrainsMono.ttf", 500, "cfg_clock_font_jetbrains", "JetBrains Mono"),
]

# (character in the time string, resource-name suffix)
GLYPHS = [(str(d), str(d)) for d in range(10)] + [(":", "colon")]


def load_font(ttf: str, weight: int, size: int) -> ImageFont.FreeTypeFont:
    font = ImageFont.truetype(str(FONT_DIR / ttf), size)
    axes = font.get_variation_axes()
    if axes:
        values = []
        for axis in axes:
            name = axis["name"]
            name = name.decode() if isinstance(name, bytes) else name
            if name.lower() == "weight":
                values.append(max(axis["minimum"], min(axis["maximum"], weight)))
            elif name.lower().startswith("optical"):
                values.append(max(axis["minimum"], min(axis["maximum"], 28)))
            else:
                values.append(axis["default"])
        font.set_variation_by_axes(values)
    return font


def render_glyphs(ttf: str, weight: int) -> dict:
    """Return {resource suffix: RGBA image}. Digits share one cell width and baseline."""
    font = load_font(ttf, weight, EM)
    ascent, descent = font.getmetrics()
    height = ascent + descent
    digit_cell = math.ceil(max(font.getlength(str(d)) for d in range(10)))
    out = {}
    for ch, suffix in GLYPHS:
        advance = font.getlength(ch)
        width = digit_cell if ch.isdigit() else math.ceil(advance)
        img = Image.new("RGBA", (width, height), (0, 0, 0, 0))
        ImageDraw.Draw(img).text(
            ((width - advance) / 2, ascent),
            ch,
            font=font,
            fill=(255, 255, 255, 255),
            anchor="ls",
        )
        out[suffix] = img
    return out


def character_lines(slug: str, glyphs: dict) -> str:
    lines = []
    for ch, suffix in GLYPHS:
        img = glyphs[suffix]
        lines.append(
            f'        <Character name="{ch}" resource="bf_{slug}_{suffix}" '
            f'width="{img.width}" height="{img.height}" />'
        )
    return "\n".join(lines)


def bitmap_fonts_block(all_glyphs: dict) -> str:
    parts = ["  <!-- bf-block:begin -->", "  <BitmapFonts>"]
    for slug, _id, _ttf, _w, _key, _label in BITMAP_FONTS:
        parts.append(f'    <BitmapFont name="bf_{slug}">')
        parts.append(character_lines(slug, all_glyphs[slug]))
        parts.append("    </BitmapFont>")
    parts.append("  </BitmapFonts>")
    parts.append("  <!-- bf-block:end -->")
    return "\n".join(parts)


def option_lines() -> str:
    lines = ["          <!-- bf-options:begin -->"]
    for slug, opt_id, _ttf, _w, key, _label in BITMAP_FONTS:
        lines.append(
            f'          <ListOption id="{opt_id}" displayName="{key}" icon="prev_font_{opt_id}" />'
        )
    lines.append("          <!-- bf-options:end -->")
    return "\n".join(lines)


def group_lines() -> str:
    """Digital groups for each bitmap font.

    Gate visibility with Transform alpha — WFF ignores expression strings in the
    Group alpha= attribute. The template post-processor adds the time-format
    variants to these and the device-font clocks in one shared pass.
    """
    parts = ["        <!-- bf-groups:begin -->"]
    for slug, opt_id, _ttf, _w, _key, _label in BITMAP_FONTS:
        y_transform = (
            "([CONFIGURATION.timePosition] == 0 ? 55 : "
            "([CONFIGURATION.timePosition] == 1 ? 175 : "
            "([CONFIGURATION.timePosition] == 2 ? 275 : "
            "([CONFIGURATION.timePosition] == 3 ? 35 : 295))))"
        )
        alpha_expr = f"([CONFIGURATION.clockFont] == {opt_id} ? 255 : 0)"
        # TimeText forbids Transform children (only Variant + Font/BitmapFont).
        # Drive timePosition via Group y Transform; keep TimeText at y=0.
        parts.append(
            f'          <Group x="0" y="0" width="450" height="450" name="bf_{slug}">\n'
            f'            <Transform target="alpha" value="{alpha_expr}" />\n'
            f'            <Transform target="y" value="{y_transform}" />\n'
            f'            <DigitalClock x="0" y="0" width="450" height="100">\n'
            f'              <TimeText format="hh:mm" hourFormat="SYNC_TO_DEVICE" align="CENTER"\n'
            f'                        x="0" y="0" width="450" height="100" alpha="255">\n'
            f'                <Variant mode="AMBIENT" target="alpha" value="0" />\n'
            f'                <BitmapFont family="bf_{slug}" size="{DIGIT_SIZE_ATTR}"\n'
            f'                            color="[CONFIGURATION.clockColor.0]" />\n'
            f"              </TimeText>\n"
            f'              <TimeText format="hh:mm" hourFormat="SYNC_TO_DEVICE" align="CENTER"\n'
            f'                        x="0" y="0" width="450" height="100" alpha="0">\n'
            f'                <Variant mode="AMBIENT" target="alpha" value="255" />\n'
            f'                <BitmapFont family="bf_{slug}" size="{DIGIT_SIZE_ATTR}"\n'
            f'                            color="[CONFIGURATION.clockColor.1]" />\n'
            f"              </TimeText>\n"
            f"            </DigitalClock>\n"
            f"          </Group>"
        )
    parts.append("        <!-- bf-groups:end -->")
    return "\n".join(parts)


def replace_or_insert(text: str, begin: str, end: str, block: str, anchor_fn) -> str:
    """Replace the marked region if present, else insert `block` at anchor_fn(text)."""
    pattern = re.compile(re.escape(begin) + r".*?" + re.escape(end), re.S)
    if pattern.search(text):
        return pattern.sub(lambda _m: block, text, count=1)
    pos = anchor_fn(text)
    return text[:pos] + block + "\n" + text[pos:]


def patch_xml(path: Path, all_glyphs: dict) -> None:
    text = path.read_text()

    # 1. BitmapFonts block, before <Scene>.
    text = replace_or_insert(
        text,
        "  <!-- bf-block:begin -->",
        "  <!-- bf-block:end -->",
        bitmap_fonts_block(all_glyphs),
        lambda t: t.index("  <Scene"),
    )

    # 2. Font options. Insert after the last existing clockFont option (or replace the region).
    if "<!-- bf-options:begin -->" in text:
        text = re.sub(
            r"          <!-- bf-options:begin -->.*?<!-- bf-options:end -->",
            lambda _m: option_lines(),
            text,
            count=1,
            flags=re.S,
        )
    else:
        m = re.search(r'\n\s*<ListOption id="4" displayName="cfg_clock_font_condensed"[^>]*/>', text)
        if m is None:
            raise SystemExit(f"{path}: clockFont condensed option not found")
        text = text[: m.end()] + "\n" + option_lines() + text[m.end():]

    # 3. Digital groups, inside the displayStyle digital_root group (before its closing </Group>).
    if "<!-- bf-groups:begin -->" in text:
        text = re.sub(
            r"        <!-- bf-groups:begin -->.*?<!-- bf-groups:end -->",
            lambda _m: group_lines(),
            text,
            count=1,
            flags=re.S,
        )
    else:
        root = text.index('name="digital_root"')
        option_end = text.index("</ListOption>", root)
        close_root = text.rindex("</Group>", root, option_end)
        text = text[:close_root] + group_lines() + "\n        " + text[close_root:]

    path.write_text(text)


def ensure_string(path: Path, name: str, value: str) -> None:
    text = path.read_text()
    pattern = rf'(<string name="{re.escape(name)}">)(.*?)(</string>)'
    if re.search(pattern, text):
        text = re.sub(pattern, lambda m: f"{m.group(1)}{value}{m.group(3)}", text, count=1)
    else:
        text = text.replace("</resources>", f'    <string name="{name}">{value}</string>\n</resources>')
    path.write_text(text)


def main() -> None:
    all_glyphs = {}
    for slug, _id, ttf, weight, _key, _label in BITMAP_FONTS:
        all_glyphs[slug] = render_glyphs(ttf, weight)
        print(f"baked {slug}: {len(GLYPHS)} glyphs, cell {all_glyphs[slug]['0'].size}")

    face_dirs = sorted(p for p in FACES.glob("face-*") if p.is_dir())
    for face in face_dirs:
        if (face / ".hand-authored").exists():
            print(f"SKIP {face.name} (hand-authored)")
            continue
        drawable = face / "src/main/res/drawable-nodpi"
        drawable.mkdir(parents=True, exist_ok=True)
        for slug, glyphs in all_glyphs.items():
            for suffix, img in glyphs.items():
                img.save(drawable / f"bf_{slug}_{suffix}.png", optimize=True)
        raw = face / "src/main/res/raw/watchface.xml"
        if raw.exists():
            patch_xml(raw, all_glyphs)
        strings = face / "src/main/res/values/strings.xml"
        if strings.exists():
            for _slug, _id, _ttf, _w, key, label in BITMAP_FONTS:
                ensure_string(strings, key, label)
        print(f"OK {face.name}")

    for tpl in TEMPLATES:
        patch_xml(tpl, all_glyphs)
        print(f"OK {tpl.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
