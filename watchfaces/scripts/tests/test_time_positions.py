"""Checks that all generated WFF clocks share safe, centered position bounds."""
import importlib.util
from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET

WATCHFACES = Path(__file__).resolve().parents[2]
SCRIPTS = WATCHFACES / "scripts"


def load_script(name):
    spec = importlib.util.spec_from_file_location(name, SCRIPTS / f"{name}.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class TimePositionTest(unittest.TestCase):
    def test_positions_and_clock_bounds_in_templates_and_faces(self):
        files = list((WATCHFACES / "wff").glob("watchface*.template.xml"))
        files += [p for p in WATCHFACES.glob("face-*/src/main/res/raw/watchface.xml")
                  if not (p.parents[4] / ".hand-authored").exists()]
        self.assertEqual(len(files), 7)
        pattern = re.compile(r"\[CONFIGURATION\.timePosition\] == 0 \? (\d+) : \(\[CONFIGURATION\.timePosition\] == 1 \? (\d+) : (\d+)\)")
        for path in files:
            with self.subTest(path=path):
                root = ET.parse(path).getroot()
                groups = [g for g in root.iter("Group") if g.get("name", "").startswith(("dig_t", "bf_"))]
                self.assertEqual(len(groups), 19)
                for group in groups:
                    clock = group.find("DigitalClock")
                    text = clock.findall("TimeText")
                    self.assertEqual(len(text), 2)  # interactive and ambient
                    height = int(text[0].get("height"))
                    self.assertEqual(int(clock.get("height")), height)
                    self.assertTrue(all(int(t.get("y")) == 0 and int(t.get("height")) == height for t in text))
                    transform = group.find("Transform[@target='y']")
                    match = pattern.search(transform.get("value"))
                    self.assertIsNotNone(match, group.get("name"))
                    top, center, bottom = map(int, match.groups())
                    self.assertEqual((top, center, bottom), (45, 165, 265) if height == 120 else (55, 175, 275))
                    self.assertEqual(center + height / 2, 225)
                    self.assertGreaterEqual(top, 40)
                    self.assertLessEqual(bottom + height, 390)

    def test_bitmap_generator_and_preview_positions_match_templates(self):
        bitmap = load_script("bitmap_fonts")
        previews = load_script("option_previews")
        self.assertEqual(previews.POSITIONS, {0: 55, 1: 175, 2: 275})
        generated = ET.fromstring(f"<root>{bitmap.group_lines()}</root>")
        template = ET.parse(WATCHFACES / "wff" / "watchface.template.xml").getroot()
        for group in generated.findall("Group"):
            actual = template.find(f".//Group[@name='{group.get('name')}']")
            self.assertEqual(
                ET.canonicalize(ET.tostring(group, encoding="unicode"), strip_text=True),
                ET.canonicalize(ET.tostring(actual, encoding="unicode"), strip_text=True),
            )


if __name__ == "__main__":
    unittest.main()
