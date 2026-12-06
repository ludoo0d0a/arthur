#!/usr/bin/env python3
"""Generate a seamless ambient loop for one genart with MusicGen (local, Apple Silicon MPS).

Prompt source: docs/genart/<slug>.md, block under "## Prompt MusicGen" (fallback: "## Prompt musique").
Output: <out-dir>/<slug>.m4a (AAC), plus optional <slug>.wav with --keep-wav.
"""
from __future__ import annotations

import argparse
import re
import subprocess
import sys
import time
from pathlib import Path

import numpy as np
import scipy.io.wavfile as wavfile
import torch
from transformers import AutoProcessor, MusicgenForConditionalGeneration

REPO = Path(__file__).resolve().parents[2]
DOCS = REPO / "docs" / "genart"
DEFAULT_OUT = Path.home() / "arthur-genart-music"
MUSICGEN_FRAME_RATE = 50  # tokens per second of audio for MusicGen's EnCodec decoder
MAX_DURATION = 30  # MusicGen is trained on 30 s windows; longer output degrades


def read_prompt(slug: str) -> str:
    md = DOCS / f"{slug}.md"
    if not md.is_file():
        sys.exit(f"Doc introuvable : {md}")
    text = md.read_text(encoding="utf-8")
    # MusicGen wants a short caption; the long "Prompt musique" block is written for Flow Music.
    match = re.search(r"## Prompt MusicGen.*?```text\n(.*?)\n```", text, re.S) or re.search(
        r"## Prompt musique.*?```text\n(.*?)\n```", text, re.S
    )
    if not match:
        sys.exit(f"Bloc '## Prompt MusicGen' introuvable dans {md}")
    return match.group(1).strip()


def pick_device(requested: str) -> str:
    if requested != "auto":
        return requested
    if torch.backends.mps.is_available():
        return "mps"
    if torch.cuda.is_available():
        return "cuda"
    return "cpu"


def make_seamless_loop(wav: np.ndarray, sr: int, crossfade_s: float) -> np.ndarray:
    """Turn a clip into a loop: the head is blended with the tail so the end flows into the start.

    Drops the last `n` samples (they are re-used as the start of the blend), then ramps the
    first `n` samples from the tail (w=0) to the original head (w=1).
    """
    n = int(crossfade_s * sr)
    if n <= 0 or n * 2 >= len(wav):
        return wav
    head, tail = wav[:n], wav[-n:]
    w = np.linspace(0.0, 1.0, n, dtype=np.float32)[:, None]
    body = wav[:-n].copy()
    body[:n] = tail * (1.0 - w) + head * w
    return body


def encode_m4a(wav_path: Path, m4a_path: Path, bitrate: str) -> None:
    subprocess.run(
        [
            "ffmpeg", "-y", "-loglevel", "error",
            "-i", str(wav_path),
            "-c:a", "aac", "-b:a", bitrate,
            "-movflags", "+faststart",
            str(m4a_path),
        ],
        check=True,
    )


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--slug", required=True, help="genart slug, e.g. airbubbles (docs/genart/<slug>.md)")
    parser.add_argument("--model", default="facebook/musicgen-stereo-medium", help="HF model id (musicgen-small|medium|large, musicgen-stereo-*)")
    parser.add_argument("--prompt", default=None, help="override the prompt read from the doc")
    parser.add_argument("--temperature", type=float, default=1.0)
    parser.add_argument("--top-k", type=int, default=250)
    parser.add_argument("--name", default=None, help="output basename (default: slug)")
    parser.add_argument("--duration", type=int, default=30, help=f"seconds, 1-{MAX_DURATION}")
    parser.add_argument("--crossfade", type=float, default=2.0, help="loop crossfade in seconds (0 disables)")
    parser.add_argument("--guidance", type=float, default=3.0, help="classifier-free guidance scale")
    parser.add_argument("--seed", type=int, default=None, help="random seed (default: random)")
    parser.add_argument("--device", default="auto", help="auto|mps|cuda|cpu")
    parser.add_argument("--bitrate", default="192k", help="AAC bitrate")
    parser.add_argument("--out-dir", type=Path, default=DEFAULT_OUT)
    parser.add_argument("--keep-wav", action="store_true", help="also keep the intermediate WAV")
    args = parser.parse_args()

    if not 1 <= args.duration <= MAX_DURATION:
        sys.exit(f"--duration doit être entre 1 et {MAX_DURATION} s")

    prompt = args.prompt or read_prompt(args.slug)
    device = pick_device(args.device)
    seed = args.seed if args.seed is not None else int(time.time()) % 2**31
    print(f"[{args.slug}] model={args.model} device={device} seed={seed} duration={args.duration}s")
    print(f"[{args.slug}] prompt: {prompt[:140]}{'...' if len(prompt) > 140 else ''}")

    processor = AutoProcessor.from_pretrained(args.model)
    model = MusicgenForConditionalGeneration.from_pretrained(args.model).to(device)
    model.eval()

    torch.manual_seed(seed)
    inputs = processor(text=[prompt], padding=True, return_tensors="pt").to(device)
    max_new_tokens = args.duration * MUSICGEN_FRAME_RATE

    t0 = time.time()
    with torch.inference_mode():
        audio = model.generate(
            **inputs,
            do_sample=True,
            guidance_scale=args.guidance,
            temperature=args.temperature,
            top_k=args.top_k,
            max_new_tokens=max_new_tokens,
        )
    print(f"[{args.slug}] generated in {time.time() - t0:.1f}s")

    sr = model.config.audio_encoder.sampling_rate
    wav = audio[0].float().cpu().numpy().T  # (samples, channels): 1 for mono models, 2 for stereo
    wav = make_seamless_loop(wav, sr, args.crossfade)
    peak = float(np.max(np.abs(wav))) or 1.0
    pcm = (np.clip(wav / peak * 0.9, -1.0, 1.0) * 32767).astype(np.int16)

    args.out_dir.mkdir(parents=True, exist_ok=True)
    name = args.name or args.slug
    wav_path = args.out_dir / f"{name}.wav"
    m4a_path = args.out_dir / f"{name}.m4a"
    wavfile.write(wav_path, sr, pcm)
    encode_m4a(wav_path, m4a_path, args.bitrate)
    if not args.keep_wav:
        wav_path.unlink()
    print(f"[{args.slug}] -> {m4a_path}")


if __name__ == "__main__":
    main()
