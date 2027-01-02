#!/usr/bin/env python3
"""Watchface Play publication helper.

Goal: make watchface publication repeatable without ad hoc manual steps.

This script reads per-face metadata from
``doc/playstore/watchfaces/<slug>/listings/<version>/manifest.json`` and can:

- print Play Console / Play track status
- generate listing assets
- publish listings
- upload local AABs to a Wear track, skipping already-uploaded versionCodes
- print the remaining Console-only checklist URLs
- bootstrap playConsole appId / Console URLs into a face listing manifest

Manual Play Console forms still exist (content rating, data safety, trader status,
etc.), but this script centralizes everything that is safely automatable.

For first-time app create + declarations, see geoking-tools
``play-console-init/`` via ``./scripts/play-console-init.sh``
(``init-config --slug <slug>``, config in ``scripts/play-console/<slug>.json``).
"""

from __future__ import annotations

import argparse
import json
import subprocess
import sys
import time
from pathlib import Path
from typing import Any

from google.oauth2 import service_account
from googleapiclient.discovery import build
from googleapiclient.errors import HttpError
from googleapiclient.http import MediaFileUpload

ROOT = Path(__file__).resolve().parents[2]
WATCHFACES_DIR = ROOT / "doc" / "playstore" / "watchfaces"
DEFAULT_SA = ROOT / "scripts" / ".play-service-account.json"
SCOPE = "https://www.googleapis.com/auth/androidpublisher"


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


def load_watchface_manifests() -> list[dict[str, Any]]:
    manifests: list[dict[str, Any]] = []
    for path in sorted(WATCHFACES_DIR.glob("*/listings/*/manifest.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        data["_manifestPath"] = str(path)
        manifests.append(data)
    if not manifests:
        raise SystemExit(f"No watchface manifests found under {WATCHFACES_DIR}")
    return manifests


def selected_manifests(slug: str | None) -> list[dict[str, Any]]:
    manifests = load_watchface_manifests()
    if not slug:
        return manifests
    selected = [m for m in manifests if m.get("slug") == slug]
    if not selected:
        raise SystemExit(f"Unknown slug: {slug}")
    return selected


def slug_choices() -> list[str]:
    return [str(m.get("slug")) for m in load_watchface_manifests()]


def run_python(script: Path, *args: str) -> None:
    cmd = [sys.executable, str(script), *args]
    subprocess.run(cmd, cwd=ROOT, check=True)


def run_generate(slug: str | None) -> None:
    args: list[str] = []
    if slug:
        args = ["--slug", slug]
    run_python(ROOT / "watchfaces" / "scripts" / "gen_listing_assets.py", *args)


def run_publish_listings(slug: str | None, *, draft: bool) -> None:
    args = ["--draft" if draft else "--commit"]
    if slug:
        args.extend(["--slug", slug])
    run_python(ROOT / "watchfaces" / "scripts" / "publish_listings.py", *args)


def aab_path_for_slug(slug: str) -> Path:
    return ROOT / "watchfaces" / "_release-aabs" / f"face-{slug}-release.aab"


def upload_release(
    svc,
    *,
    package: str,
    slug: str,
    track: str,
    draft: bool,
) -> None:
    aab = aab_path_for_slug(slug)
    if not aab.is_file():
        raise SystemExit(f"Missing AAB for {slug}: {aab}")

    print(f"\n📦 release {slug} → {package}")
    edit = svc.edits().insert(packageName=package, body={}).execute()
    edit_id = edit["id"]
    print(f"  edit {edit_id}")
    try:
        media = MediaFileUpload(
            str(aab), mimetype="application/octet-stream", resumable=False
        )
        try:
            bundle = svc.edits().bundles().upload(
                packageName=package,
                editId=edit_id,
                media_body=media,
            ).execute()
        except HttpError as e:
            body = e.content.decode("utf-8", errors="replace") if e.content else str(e)
            if e.resp.status == 403 and "Version code" in body and "already been used" in body:
                print("  ✓ bundle already uploaded on Play; skipping upload")
                svc.edits().delete(packageName=package, editId=edit_id).execute()
                return
            raise

        version_code = str(bundle["versionCode"])
        print(f"  versionCode {version_code}")
        svc.edits().tracks().update(
            packageName=package,
            editId=edit_id,
            track=track,
            body={"releases": [{"versionCodes": [version_code], "status": "completed"}]},
        ).execute()
        print(f"  ✓ track {track} updated")
        try:
            svc.edits().commit(
                packageName=package,
                editId=edit_id,
                changesNotSentForReview=draft,
            ).execute()
        except HttpError as e:
            body = e.content.decode("utf-8", errors="replace") if e.content else str(e)
            if e.resp.status == 400 and "changesNotSentForReview" in body:
                print("  ⚠️  Play refuses draft flag — plain commit")
                svc.edits().commit(packageName=package, editId=edit_id).execute()
            else:
                raise
        print("  ✅ release committed")
    except Exception:
        try:
            svc.edits().delete(packageName=package, editId=edit_id).execute()
        except Exception:
            pass
        raise


def track_version_codes(track_payload: dict[str, Any]) -> list[str]:
    """Prefer completed releases; fall back to any release with versionCodes."""
    releases = list(track_payload.get("releases") or [])
    completed = [r for r in releases if r.get("status") == "completed"]
    ordered = completed or releases
    codes: list[str] = []
    for release in ordered:
        for code in release.get("versionCodes") or []:
            text = str(code)
            if text and text not in codes:
                codes.append(text)
    return codes


def promote_release(
    svc,
    *,
    package: str,
    slug: str,
    from_track: str,
    to_track: str,
    draft: bool,
) -> str:
    """Assign an already-uploaded version from from_track onto to_track (no AAB rebuild)."""
    if from_track == to_track:
        raise SystemExit(f"from_track and to_track are both {from_track}")
    if to_track in {"wear:production", "production"}:
        raise SystemExit(
            "Refusing to promote to production via this helper "
            "(use Play Console if that is intentional)."
        )

    print(f"\n⤴️  promote {slug} → {package}")
    print(f"  {from_track} → {to_track}")
    edit = svc.edits().insert(packageName=package, body={}).execute()
    edit_id = edit["id"]
    print(f"  edit {edit_id}")
    try:
        try:
            source = svc.edits().tracks().get(
                packageName=package, editId=edit_id, track=from_track
            ).execute()
        except HttpError as e:
            raise SystemExit(f"Source track {from_track} unavailable for {package}: {e}") from e

        version_codes = track_version_codes(source)
        if not version_codes:
            raise SystemExit(
                f"No versionCodes on {from_track} for {package}; "
                "upload to that track first."
            )
        print(f"  source versionCodes: {version_codes}")

        svc.edits().tracks().update(
            packageName=package,
            editId=edit_id,
            track=to_track,
            body={
                "releases": [
                    {
                        "versionCodes": version_codes,
                        "status": "completed",
                    }
                ]
            },
        ).execute()
        print(f"  ✓ track {to_track} updated")
        try:
            svc.edits().commit(
                packageName=package,
                editId=edit_id,
                changesNotSentForReview=draft,
            ).execute()
        except HttpError as e:
            body = e.content.decode("utf-8", errors="replace") if e.content else str(e)
            if e.resp.status == 400 and "changesNotSentForReview" in body:
                print("  ⚠️  Play refuses draft flag — plain commit")
                svc.edits().commit(packageName=package, editId=edit_id).execute()
            else:
                raise
        print(f"  ✅ promoted {version_codes} → {to_track}")
        return version_codes[0]
    except Exception:
        try:
            svc.edits().delete(packageName=package, editId=edit_id).execute()
        except Exception:
            pass
        raise


def cmd_status(args: argparse.Namespace) -> int:
    svc = service()
    tracks = [args.track]
    if getattr(args, "also_beta", False) and args.track != "wear:beta":
        tracks.append("wear:beta")
    for manifest in selected_manifests(args.slug):
        slug = str(manifest["slug"])
        package = str(manifest["package"])
        play_console = manifest.get("playConsole") or {}
        print(f"\n## {slug} ({package})")
        if play_console:
            print(f"dashboard: {play_console.get('dashboard', '')}")
        edit_id = svc.edits().insert(packageName=package, body={}).execute()["id"]
        try:
            bundles = svc.edits().bundles().list(
                packageName=package, editId=edit_id
            ).execute().get("bundles", [])
            print(f"bundles: {[b.get('versionCode') for b in bundles]}")
            for track_name in tracks:
                try:
                    track = svc.edits().tracks().get(
                        packageName=package, editId=edit_id, track=track_name
                    ).execute()
                    releases = track.get("releases", [])
                    print(
                        f"{track_name}: "
                        f"{[(r.get('status'), r.get('versionCodes')) for r in releases]}"
                    )
                except HttpError as e:
                    print(f"{track_name}: {e}")
        finally:
            svc.edits().delete(packageName=package, editId=edit_id).execute()
    return 0


def cmd_promote(args: argparse.Namespace) -> int:
    from_track = str(args.from_track)
    to_track = str(args.to_track)
    if not from_track.startswith("wear:"):
        from_track = f"wear:{from_track}"
    if not to_track.startswith("wear:"):
        to_track = f"wear:{to_track}"
    svc = service()
    failures: list[str] = []
    for manifest in selected_manifests(args.slug):
        slug = str(manifest["slug"])
        package = str(manifest["package"])
        try:
            promote_release(
                svc,
                package=package,
                slug=slug,
                from_track=from_track,
                to_track=to_track,
                draft=bool(args.draft),
            )
        except Exception as e:
            print(f"❌ promote failed for {slug}: {e}", file=sys.stderr)
            failures.append(slug)
        time.sleep(1)
    if failures:
        print(f"\n❌ failed: {', '.join(failures)}", file=sys.stderr)
        return 1
    print(f"\n✅ promoted to {to_track}")
    return 0


DEVELOPER_ID = "8648842673731499425"


def build_play_console_block(
    *,
    app_id: str,
    developer_id: str = DEVELOPER_ID,
    opt_in_url: str | None = None,
) -> dict[str, str]:
    if not app_id.isdigit():
        raise SystemExit(f"Invalid appId (digits only expected): {app_id}")
    base = (
        f"https://play.google.com/console/u/0/developers/{developer_id}/app/{app_id}"
    )
    block: dict[str, str] = {
        "developerId": developer_id,
        "appId": app_id,
        "dashboard": f"{base}/app-dashboard",
        "storeListing": f"{base}/main-store-listing",
        "appContent": f"{base}/app-content/overview",
        "releases": f"{base}/releases/overview",
        "publishing": f"{base}/publishing",
        "internalTesting": f"{base}/tracks/internal-testing",
        # Wear OS form factor + dedicated wear:* tracks (required before CI wear:internal).
        "advancedDistribution": f"{base}/advanced-distribution?tab=releaseTypes",
    }
    if opt_in_url:
        block["optInUrl"] = opt_in_url
    return block


def cmd_bootstrap(args: argparse.Namespace) -> int:
    """Write playConsole URLs into the listing manifest after Create app."""
    manifests = selected_manifests(args.slug)
    if len(manifests) != 1:
        raise SystemExit("bootstrap requires --slug for a single face")
    manifest = manifests[0]
    path = Path(str(manifest["_manifestPath"]))
    data = json.loads(path.read_text(encoding="utf-8"))
    prev = data.get("playConsole") if isinstance(data.get("playConsole"), dict) else {}
    opt_in = args.opt_in_url or (prev.get("optInUrl") if isinstance(prev, dict) else None)
    block = build_play_console_block(
        app_id=str(args.app_id),
        developer_id=str(args.developer_id or DEVELOPER_ID),
        opt_in_url=str(opt_in) if opt_in else None,
    )
    data["playConsole"] = block
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print(f"✓ wrote playConsole → {path}")
    print(f"  appId: {block['appId']}")
    print(f"  dashboard: {block['dashboard']}")
    return 0


def cmd_checklist(args: argparse.Namespace) -> int:
    for manifest in selected_manifests(args.slug):
        slug = str(manifest["slug"])
        play_console = manifest.get("playConsole") or {}
        print(f"\n## {slug}")
        print(f"manifest: {manifest['_manifestPath']}")
        print(f"dashboard: {play_console.get('dashboard', '')}")
        print(f"store listing: {play_console.get('storeListing', '')}")
        print(f"app content: {play_console.get('appContent', '')}")
        print(f"releases: {play_console.get('releases', '')}")
        print(f"publishing: {play_console.get('publishing', '')}")
        print(f"internal testing: {play_console.get('internalTesting', '')}")
        print(
            "Wear form factor (before wear:internal): "
            f"{play_console.get('advancedDistribution', '')}"
        )
        print(f"tester join: {play_console.get('optInUrl', '')}")
        print("manual Play Console items still required:")
        print(
            "- Wear OS form factor "
            "(advancedDistribution → Ajouter un facteur de forme → Wear OS)"
        )
        print("- Trader status")
        print("- Content rating / IARC")
        print("- Data safety")
        print("- Health")
        print("- Final publishing overview review")
    return 0


def cmd_publish(args: argparse.Namespace) -> int:
    if args.generate:
        run_generate(args.slug)
    run_publish_listings(args.slug, draft=args.draft)
    svc = service()
    failures: list[str] = []
    for manifest in selected_manifests(args.slug):
        slug = str(manifest["slug"])
        package = str(manifest["package"])
        try:
            upload_release(
                svc,
                package=package,
                slug=slug,
                track=args.track,
                draft=args.draft,
            )
        except Exception as e:
            print(f"❌ release failed for {slug}: {e}", file=sys.stderr)
            failures.append(slug)
        time.sleep(2)
    if failures:
        print(f"\n❌ failed: {', '.join(failures)}", file=sys.stderr)
        return 1
    print("\n✅ watchface Play publish pipeline finished")
    return 0


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest="command", required=True)

    def add_slug_arg(p: argparse.ArgumentParser) -> None:
        choices = slug_choices()
        p.add_argument("--slug", choices=choices, help="Single face (default: all)")

    p_status = sub.add_parser("status", help="Show Play bundle/track status")
    add_slug_arg(p_status)
    p_status.add_argument("--track", default="wear:internal")
    p_status.add_argument(
        "--also-beta",
        action="store_true",
        help="Also print wear:beta alongside --track",
    )
    p_status.set_defaults(func=cmd_status)

    p_checklist = sub.add_parser(
        "checklist", help="Print manual Play Console checklist + URLs"
    )
    add_slug_arg(p_checklist)
    p_checklist.set_defaults(func=cmd_checklist)

    p_boot = sub.add_parser(
        "bootstrap",
        help="Write playConsole appId + Console URLs into a face listing manifest",
    )
    p_boot.add_argument("--slug", required=True, choices=slug_choices())
    p_boot.add_argument("--app-id", required=True, dest="app_id")
    p_boot.add_argument("--developer-id", dest="developer_id", default=DEVELOPER_ID)
    p_boot.add_argument("--opt-in-url", dest="opt_in_url", default="")
    p_boot.set_defaults(func=cmd_bootstrap)

    p_publish = sub.add_parser(
        "publish",
        help="Generate assets, publish listings, and upload releases to Play",
    )
    add_slug_arg(p_publish)
    p_publish.add_argument("--generate", action="store_true")
    p_publish.add_argument("--track", default="wear:internal")
    mode = p_publish.add_mutually_exclusive_group()
    mode.add_argument("--draft", action="store_true")
    mode.add_argument("--commit", action="store_true")
    p_publish.set_defaults(func=cmd_publish)

    p_promote = sub.add_parser(
        "promote",
        help="Promote an existing Wear track release to another Wear track (no rebuild)",
    )
    add_slug_arg(p_promote)
    p_promote.add_argument(
        "--from-track",
        default="wear:internal",
        dest="from_track",
        help="Source Wear track (wear:internal or internal)",
    )
    p_promote.add_argument(
        "--to-track",
        default="wear:beta",
        dest="to_track",
        help="Destination Wear track (wear:beta / open testing; not production)",
    )
    promote_mode = p_promote.add_mutually_exclusive_group()
    promote_mode.add_argument("--draft", action="store_true")
    promote_mode.add_argument("--commit", action="store_true")
    p_promote.set_defaults(func=cmd_promote)
    return parser


def main() -> int:
    parser = build_parser()
    args = parser.parse_args()
    if args.command in {"publish", "promote"} and not getattr(
        args, "draft", False
    ) and not getattr(args, "commit", False):
        # promote defaults to a real commit (open testing); publish still drafts.
        args.draft = args.command == "publish"
    return int(args.func(args))


if __name__ == "__main__":
    raise SystemExit(main())
