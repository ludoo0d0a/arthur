#!/usr/bin/env python3
"""Generate a genart ambient loop with ACE-Step 1.5 through its local REST API.

Requires the API server running (default http://127.0.0.1:8001), started from the ACE-Step repo with
    ./start_api_server_macos.sh
Caption: the "## Prompt MusicGen" block of docs/genart/<slug>.md (fallback "## Prompt musique").
Output: <out-dir>/<name>.m4a  (name defaults to "acestep-<slug>").
"""
from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_music import DOCS, DEFAULT_OUT, encode_m4a, make_seamless_loop, read_prompt  # noqa: E402

import numpy as np  # noqa: E402
import scipy.io.wavfile as wavfile  # noqa: E402

CAPTION_MAX = 512  # ACE-Step caption limit
POLL_SECONDS = 3


def call(base: str, path: str, payload: dict | None = None, method: str = "POST", timeout: int = 60):
    data = json.dumps(payload).encode() if payload is not None else None
    req = urllib.request.Request(base + path, data=data, method=method,
                                 headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        body = json.loads(resp.read().decode())
    if body.get("code") != 200:
        raise RuntimeError(f"{path}: {body.get('error')}")
    return body["data"]


def check_server(base: str) -> None:
    try:
        call(base, "/v1/stats", method="GET", timeout=5)
    except (urllib.error.URLError, OSError) as exc:
        sys.exit(f"Serveur ACE-Step injoignable sur {base} ({exc}).\n"
                 "Lance-le : cd ~/dev/ia/ACE-Step-1.5 && ./start_api_server_macos.sh")


def extract_bpm(caption: str) -> int | None:
    m = re.search(r"(\d{2,3})\s*bpm", caption, re.I)
    return int(m.group(1)) if m else None


def main() -> None:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--slug", required=True)
    p.add_argument("--prompt", default=None, help="override the caption read from the doc")
    p.add_argument("--duration", type=float, default=60, help="seconds, 10-600")
    p.add_argument("--bpm", type=int, default=None, help="default: BPM found in the caption")
    p.add_argument("--key", default="", help='e.g. "F# Major" (empty = auto)')
    p.add_argument("--model", default="acestep-v15-turbo", help="DiT model (see /v1/models)")
    p.add_argument("--steps", type=int, default=8, help="inference steps (turbo: 8 recommended)")
    p.add_argument("--seed", type=int, default=None, help="default: random")
    p.add_argument("--instrumental", action=argparse.BooleanOptionalAction, default=True)
    p.add_argument("--crossfade", type=float, default=2.0)
    p.add_argument("--api", default="http://127.0.0.1:8001")
    p.add_argument("--name", default=None, help="output basename (default: acestep-<slug>)")
    p.add_argument("--out-dir", type=Path, default=DEFAULT_OUT)
    p.add_argument("--keep-wav", action="store_true")
    args = p.parse_args()

    if not 10 <= args.duration <= 600:
        sys.exit("--duration doit être entre 10 et 600 s")
    caption = (args.prompt or read_prompt(args.slug)).strip()
    if len(caption) > CAPTION_MAX:
        caption = caption[:CAPTION_MAX].rsplit(",", 1)[0]
    bpm = args.bpm or extract_bpm(caption)
    seed = args.seed if args.seed is not None else int(time.time()) % 2**31

    check_server(args.api)
    print(f"[{args.slug}] model={args.model} steps={args.steps} duration={args.duration}s bpm={bpm} seed={seed}")
    print(f"[{args.slug}] caption: {caption[:140]}{'...' if len(caption) > 140 else ''}")

    payload = {
        "prompt": caption,
        "lyrics": "[Instrumental]" if args.instrumental else "",
        "thinking": False,  # skip the 5Hz LM: direct text-to-music, faster and no paroles
        "audio_duration": args.duration,
        "bpm": bpm,
        "key_scale": args.key,
        "model": args.model,
        "inference_steps": args.steps,
        "use_random_seed": False,
        "seed": seed,
        "batch_size": 1,
        "audio_format": "wav",
    }
    t0 = time.time()
    task_id = call(args.api, "/release_task", payload)["task_id"]
    print(f"[{args.slug}] task {task_id}")

    while True:
        time.sleep(POLL_SECONDS)
        items = call(args.api, "/query_result", {"task_id_list": [task_id]})
        item = items[0]
        if item["status"] == 2:
            sys.exit(f"[{args.slug}] échec : {item.get('result')}")
        if item["status"] == 1:
            result = json.loads(item["result"])[0]
            break

    audio_url = result["file"]
    print(f"[{args.slug}] generated in {time.time() - t0:.1f}s")
    raw = urllib.request.urlopen(args.api + audio_url, timeout=120).read()
    args.out_dir.mkdir(parents=True, exist_ok=True)
    name = args.name or f"acestep-{args.slug}"
    wav_path = args.out_dir / f"{name}.wav"
    m4a_path = args.out_dir / f"{name}.m4a"
    wav_path.write_bytes(raw)

    sr, data = wavfile.read(wav_path)
    data = data.astype(np.float32) / (np.iinfo(data.dtype).max if data.dtype.kind == "i" else 1.0)
    peak = float(np.max(np.abs(data))) or 1.0
    data = make_seamless_loop(data / peak * 0.9, sr, args.crossfade)
    wavfile.write(wav_path, sr, (np.clip(data, -1, 1) * 32767).astype(np.int16))
    encode_m4a(wav_path, m4a_path, "192k")
    if not args.keep_wav:
        wav_path.unlink()
    print(f"[{args.slug}] -> {m4a_path}")


if __name__ == "__main__":
    main()
