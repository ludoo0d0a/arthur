#!/usr/bin/env python3
"""Upload per-face Play Store listings (text + icon + feature graphic + wear shots).

Reads packs from ``doc/playstore/watchfaces/<slug>/listings/<version>/`` produced by
``watchface_gen_listing_assets.py``.

Auth: ``GOOGLE_APPLICATION_CREDENTIALS`` or ``scripts/.play-service-account.json``.

Usage:
  python3 scripts/playstore/watchface_publish_listings.py --dry-run
  python3 scripts/playstore/watchface_publish_listings.py --draft
  python3 scripts/playstore/watchface_publish_listings.py --commit --slug aurora
"""

from __future__ import annotations

import argparse
import json
import sys
import time
from pathlib import Path

from google.oauth2 import service_account
from googleapiclient.discovery import build
from googleapiclient.errors import HttpError
from googleapiclient.http import MediaFileUpload

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_SA = ROOT / "scripts" / ".play-service-account.json"
SCOPE = "https://www.googleapis.com/auth/androidpublisher"
VERSION = "1.0.0"
SLUGS = ("aurora", "nebula", "fireflies", "silk", "seasons")


def resolve_sa() -> Path:
    import os

    env = os.environ.get("GOOGLE_APPLICATION_CREDENTIALS")
    if env and Path(env).is_file():
        return Path(env)
    if DEFAULT_SA.is_file():
        return DEFAULT_SA
    raise SystemExit("Missing Play service account JSON")


def service():
    creds = service_account.Credentials.from_service_account_file(
        str(resolve_sa()), scopes=[SCOPE]
    )
    print(f"🔑 SA: {creds.service_account_email}")
    return build("androidpublisher", "v3", credentials=creds, cache_discovery=False)


def mime(path: Path) -> str:
    ext = path.suffix.lower()
    if ext in {".jpg", ".jpeg"}:
        return "image/jpeg"
    if ext == ".webp":
        return "image/webp"
    return "image/png"


def _execute_with_retry(request, *, label: str, attempts: int = 6):
    last: Exception | None = None
    for i in range(1, attempts + 1):
        try:
            return request.execute()
        except HttpError as e:
            last = e
            if e.resp.status not in {429, 500, 502, 503, 504} or i == attempts:
                raise
            delay = min(60, 2 ** i)
            print(f"  ⏳ {label}: HTTP {e.resp.status}, retry {i}/{attempts} in {delay}s")
            time.sleep(delay)
    assert last is not None
    raise last


def upload_images(svc, package: str, edit_id: str, language: str, image_type: str, paths: list[Path]) -> int:
    _execute_with_retry(
        svc.edits().images().deleteall(
            packageName=package,
            editId=edit_id,
            language=language,
            imageType=image_type,
        ),
        label=f"deleteall {image_type}/{language}",
    )
    n = 0
    for path in paths:
        media = MediaFileUpload(str(path), mimetype=mime(path), resumable=False)
        _execute_with_retry(
            svc.edits().images().upload(
                packageName=package,
                editId=edit_id,
                language=language,
                imageType=image_type,
                media_body=media,
            ),
            label=f"upload {image_type}/{path.name}",
        )
        n += 1
    return n


def read_text(path: Path) -> str:
    return path.read_text(encoding="utf-8").strip()


def commit_edit(svc, package: str, edit_id: str, *, draft: bool) -> None:
    base = {"packageName": package, "editId": edit_id}
    if not draft:
        print("  🚀 commit (may send for review)")
        svc.edits().commit(**base).execute()
        return
    print("  🚀 commit draft (changesNotSentForReview=true)")
    try:
        svc.edits().commit(**base, changesNotSentForReview=True).execute()
    except HttpError as e:
        body = e.content.decode("utf-8", errors="replace") if e.content else str(e)
        if e.resp.status == 400 and "changesNotSentForReview" in body:
            print("  ⚠️  Play refuses draft flag — plain commit")
            svc.edits().commit(**base).execute()
        else:
            raise


def publish_one(svc, slug: str, *, dry_run: bool, draft: bool) -> None:
    pack = ROOT / "doc" / "playstore" / "watchfaces" / slug / "listings" / VERSION
    manifest_path = pack / "manifest.json"
    if not manifest_path.is_file():
        raise SystemExit(f"Missing listing pack: {manifest_path} (run watchface_gen_listing_assets.py)")
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    package = manifest["package"]
    assets = pack / "_assets"
    icon = assets / "icon-512.png"
    feature = assets / "feature-graphic.png"
    print(f"\n📦 {slug} → {package}")

    edit = _execute_with_retry(
        svc.edits().insert(packageName=package, body={}),
        label=f"insert edit {package}",
    )
    edit_id = edit["id"]
    print(f"  edit {edit_id}")
    try:
        for play_locale in ("en-US", "fr-FR"):
            loc = pack / play_locale
            body = {
                "language": play_locale,
                "title": read_text(loc / "title.txt"),
                "shortDescription": read_text(loc / "short_description.txt"),
                "fullDescription": read_text(loc / "full_description.txt"),
            }
            _execute_with_retry(
                svc.edits().listings().update(
                    packageName=package,
                    editId=edit_id,
                    language=play_locale,
                    body=body,
                ),
                label=f"listing {play_locale}",
            )
            print(f"  ✓ listing {play_locale}")

            # Icon + feature graphic are locale-scoped in Publisher API.
            if icon.is_file():
                n = upload_images(svc, package, edit_id, play_locale, "icon", [icon])
                print(f"  ✓ icon ×{n} ({play_locale})")
            if feature.is_file():
                n = upload_images(
                    svc, package, edit_id, play_locale, "featureGraphic", [feature]
                )
                print(f"  ✓ featureGraphic ×{n} ({play_locale})")

            wear_dir = loc / "images" / "wearOsScreenshots"
            shots = sorted(
                p
                for p in wear_dir.glob("*")
                if p.suffix.lower() in {".png", ".jpg", ".jpeg", ".webp"}
            )
            if shots:
                n = upload_images(
                    svc, package, edit_id, play_locale, "wearScreenshots", shots
                )
                print(f"  ✓ wearScreenshots ×{n} ({play_locale})")

        if dry_run:
            svc.edits().delete(packageName=package, editId=edit_id).execute()
            print("  ✅ dry-run OK (edit abandoned)")
            return

        commit_edit(svc, package, edit_id, draft=draft)
        print("  ✅ listing committed")
    except Exception:
        try:
            svc.edits().delete(packageName=package, editId=edit_id).execute()
            print("  ↩️  edit abandoned after error")
        except Exception:
            pass
        raise


def main() -> int:
    parser = argparse.ArgumentParser()
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--dry-run", action="store_true")
    mode.add_argument("--draft", action="store_true")
    mode.add_argument("--commit", action="store_true")
    parser.add_argument("--slug", choices=SLUGS, help="Single face (default: all)")
    args = parser.parse_args()

    slugs = [args.slug] if args.slug else list(SLUGS)
    svc = service()
    failures: list[str] = []
    for i, slug in enumerate(slugs):
        if i:
            time.sleep(3)
        try:
            publish_one(svc, slug, dry_run=args.dry_run, draft=args.draft)
        except HttpError as e:
            body = e.content.decode("utf-8", errors="replace") if e.content else str(e)
            print(f"  ❌ HTTP {e.resp.status}: {body[:500]}", file=sys.stderr)
            failures.append(slug)
        except Exception as e:
            print(f"  ❌ {e}", file=sys.stderr)
            failures.append(slug)

    if failures:
        print(f"\n❌ failed: {', '.join(failures)}")
        return 1
    print("\n✅ all watchface listings published")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
