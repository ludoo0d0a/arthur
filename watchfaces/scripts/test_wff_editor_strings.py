#!/usr/bin/env python3
"""Unit tests for WFF editor EN/FR wording."""

from __future__ import annotations

import unittest
from pathlib import Path

import wff_editor_strings as w


class WffEditorStringsTest(unittest.TestCase):
    def test_shared_keys_aligned(self) -> None:
        self.assertEqual(set(w.SHARED_EN), set(w.SHARED_FR))
        self.assertEqual(w.SHARED_EN["cfg_time_format"], "Time format")
        self.assertNotIn("format heure", w.SHARED_EN["cfg_time_format"].lower())
        self.assertEqual(w.SHARED_EN["cfg_type_scale"], "Text size")
        self.assertEqual(w.SHARED_EN["cfg_clock_font"], "Font")
        self.assertEqual(w.SHARED_FR["cfg_time_format"], "Format d’heure")
        self.assertEqual(w.SHARED_FR["cfg_clock_font"], "Police")

    def test_fr_label_map_covers_shipped_palettes(self) -> None:
        for en in (
            "Ocean",
            "Aurora Glow",
            "Deep Sea",
            "Midnight Silk",
            "Champagne",
            "Soft Night",
            "Spring",
            "Lit Lattice",
        ):
            self.assertIn(en, w.LABEL_FR)
            self.assertNotEqual(w.fr_label(en), "")

    def test_face_modules_pass_locale_check(self) -> None:
        for face in w.face_module_dirs():
            slug = face.name.removeprefix("face-")
            res = face / "src/main/res"
            for locale, rel in (
                ("en", "values/strings.xml"),
                ("fr", "values-fr/strings.xml"),
            ):
                problems = w.assert_locale_purity(res / rel, locale)
                self.assertEqual(
                    problems,
                    [],
                    msg=f"{slug}/{locale}: {problems}",
                )

    def test_forbidden_jargon_absent_from_en_files(self) -> None:
        for face in w.face_module_dirs():
            text = (face / "src/main/res/values/strings.xml").read_text(encoding="utf-8")
            self.assertNotIn("format heure", text.lower())
            self.assertNotIn("Night Ambient", text)
            self.assertNotIn("AmbientDark", text)
            self.assertNotIn(">HUD<", text)


if __name__ == "__main__":
    unittest.main()
