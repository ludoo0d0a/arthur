#!/usr/bin/env python3
"""Rebuild screenshots/phone/montages/{locale} from Roborazzi phone PNGs (1080×1920).

Used by generateWebsiteScreenshots so website/assets/montages stay aligned with
the framed/unframed shots that sell the app. Cover-crops with LANCZOS — no
invented UI.
"""
from __future__ import annotations

import argparse
import sys
from pathlib import Path

try:
    from PIL import Image
except ImportError as e:  # pragma: no cover
    sys.stderr.write("Pillow required: python3 -m pip install pillow\n")
    raise SystemExit(1) from e

REPO = Path(__file__).resolve().parents[1]
PHONE = REPO / "screenshots" / "phone"
TW, TH = 1080, 1920


def fit_cover(src: Path, dst: Path) -> None:
    im = Image.open(src).convert("RGBA")
    sw, sh = im.size
    scale = max(TW / sw, TH / sh)
    nw, nh = int(round(sw * scale)), int(round(sh * scale))
    resized = im.resize((nw, nh), Image.Resampling.LANCZOS)
    left = (nw - TW) // 2
    top = (nh - TH) // 2
    cropped = resized.crop((left, top, left + TW, top + TH))
    dst.parent.mkdir(parents=True, exist_ok=True)
    cropped.convert("RGB").save(dst, "PNG", optimize=True)
    print(f"✓ {src.relative_to(REPO)} → {dst.relative_to(REPO)}")


def refresh(locales: list[str]) -> int:
    missing = 0
    for lang in locales:
        phone = PHONE / lang
        framed = PHONE / "framed" / lang
        out = PHONE / "montages" / lang
        mapping = [
            (phone / "control_plane.png", out / "01_control_plane.png"),
            (phone / "control_plane_sources.png", out / "02_control_plane_sources.png"),
            (phone / "ambient.png", out / "03_ambient.png"),
            (framed / "control_plane.png", out / "04_control_plane_framed.png"),
        ]
        for src, dst in mapping:
            if not src.is_file():
                print(f"⚠ skip missing {src.relative_to(REPO)}", file=sys.stderr)
                missing += 1
                continue
            fit_cover(src, dst)
    return missing


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument(
        "--locales",
        default="en,fr",
        help="Comma-separated locales (default: en,fr)",
    )
    args = p.parse_args()
    locales = [x.strip() for x in args.locales.split(",") if x.strip()]
    if not locales:
        print("No locales", file=sys.stderr)
        return 2
    missing = refresh(locales)
    print(f"Montages refreshed for: {', '.join(locales)}")
    return 1 if missing else 0


if __name__ == "__main__":
    raise SystemExit(main())
