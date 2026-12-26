"""Unit tests for promote helpers in play_pipeline (no Play API calls)."""

from __future__ import annotations

import importlib.util
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
MODULE_PATH = ROOT / "watchfaces" / "scripts" / "play_pipeline.py"


def load_pipeline():
    spec = importlib.util.spec_from_file_location("play_pipeline", MODULE_PATH)
    assert spec and spec.loader
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


class TrackVersionCodesTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.mod = load_pipeline()

    def test_prefers_completed_release(self) -> None:
        payload = {
            "releases": [
                {"status": "draft", "versionCodes": ["10"]},
                {"status": "completed", "versionCodes": ["42", "41"]},
            ]
        }
        self.assertEqual(self.mod.track_version_codes(payload), ["42", "41"])

    def test_falls_back_when_no_completed(self) -> None:
        payload = {"releases": [{"status": "inProgress", "versionCodes": ["7"]}]}
        self.assertEqual(self.mod.track_version_codes(payload), ["7"])

    def test_empty_when_missing(self) -> None:
        self.assertEqual(self.mod.track_version_codes({}), [])
        self.assertEqual(self.mod.track_version_codes({"releases": []}), [])


if __name__ == "__main__":
    unittest.main()
