#!/usr/bin/env python3
"""Check WFF editor preview references and their packaged PNG resources."""
import unittest
from pathlib import Path
from xml.etree import ElementTree as ET

from PIL import Image

WATCHFACES = Path(__file__).resolve().parents[1]
COMMON = ("aurora", "nebula", "fireflies", "silk", "seasons")
FACES = (*COMMON, "futurist")


def config_root(path):
    root = ET.parse(path).getroot()  # Also verifies the entire document is well-formed XML.
    if root.tag != "WatchFace":
        raise ValueError(f"{path}: expected WatchFace root")
    configs = root.find("UserConfigurations")
    if configs is None:
        raise ValueError(f"{path}: missing UserConfigurations")
    return configs


def options(configs):
    """Only editor options, not the similarly named scene rendering nodes."""
    for config in configs:
        if config.tag in ("ListConfiguration", "ColorConfiguration", "Flavors"):
            for option in config.iter():
                if option.tag in ("ListOption", "ColorOption", "Flavor"):
                    yield config, option


def icon_map(configs):
    return {(config.get("id", "Flavors"), item.tag, item.get("id")): item.get("icon")
            for config, item in options(configs)}


class OptionPreviewsTest(unittest.TestCase):
    def test_packaged_icons_are_pngs_within_size_limit(self):
        for slug in FACES:
            xml = WATCHFACES / f"face-{slug}/src/main/res/raw/watchface.xml"
            resources = xml.parent.parent / "drawable-nodpi"
            entries = list(options(config_root(xml)))
            self.assertTrue(entries, f"{slug}: no configuration options")
            for config, option in entries:
                with self.subTest(face=slug, configuration=config.get("id", "Flavors"),
                                  option=option.get("id")):
                    icon = option.get("icon")
                    self.assertRegex(icon or "", r"^prev_[a-z0-9_]+$")
                    path = resources / f"{icon}.png"
                    self.assertTrue(path.is_file(), f"Missing preview: {path}")
                    with Image.open(path) as image:
                        self.assertEqual(image.format, "PNG", str(path))
                        self.assertGreater(image.width, 0)
                        self.assertGreater(image.height, 0)
                        self.assertLessEqual(image.width, 400, str(path))
                        self.assertLessEqual(image.height, 400, str(path))
                        image.load()

    def test_templates_match_packaged_names_and_defaults(self):
        for slug in COMMON:
            with self.subTest(face=slug):
                template_name = "watchface.seasons.template.xml" if slug == "seasons" else "watchface.template.xml"
                template = config_root(WATCHFACES / "wff" / template_name)
                packaged = config_root(WATCHFACES / f"face-{slug}/src/main/res/raw/watchface.xml")
                self.assertEqual(icon_map(template), icon_map(packaged))
                self.assertEqual(packaged.find("ListConfiguration[@id='palette']").get("defaultValue"), "0")
                self.assertEqual(packaged.find("ListConfiguration[@id='displayStyle']").get("defaultValue"), "0")
                self.assertEqual(packaged.find("ColorConfiguration[@id='clockColor']").get("defaultValue"), "0")
                self.assertEqual(template.find("ColorConfiguration[@id='clockColor']").get("defaultValue"), "0")
                self.assertEqual(
                    len(packaged.findall("ColorConfiguration[@id='clockColor']/ColorOption")),
                    20,
                )
                self.assertEqual(
                    len(template.findall("ColorConfiguration[@id='clockColor']/ColorOption")),
                    20,
                )
                expected_flavor = "flavor_spring_digital" if slug == "seasons" else "flavor_digital"
                self.assertEqual(template.find("Flavors").get("defaultValue"), expected_flavor)
                self.assertEqual(packaged.find("Flavors").get("defaultValue"), expected_flavor)

    def test_expected_resource_names_and_valid_defaults(self):
        for slug in FACES:
            configs = config_root(WATCHFACES / f"face-{slug}/src/main/res/raw/watchface.xml")
            for config in configs:
                if config.tag not in ("ListConfiguration", "ColorConfiguration", "Flavors"):
                    continue
                with self.subTest(face=slug, configuration=config.get("id", "Flavors")):
                    entries = [item for parent, item in options(configs) if parent is config]
                    self.assertTrue(entries)
                    self.assertIn(config.get("defaultValue"), [item.get("id") for item in entries])
                    for item in entries:
                        option_id = item.get("id")
                        if item.tag == "Flavor":
                            self.assertTrue(option_id.startswith("flavor_"))
                            self.assertEqual(item.get("icon"), "prev_flavor_" + option_id[len("flavor_"):])
                        elif config.get("id") in ("palette", "background", "clockColor", "timeFormat"):
                            prefix = {"palette": "palette", "background": "background",
                                      "clockColor": "clock_color",
                                      "timeFormat": "time_format"}[config.get("id")]
                            self.assertEqual(item.get("icon"), f"prev_{prefix}_{option_id}")
            if slug == "futurist":
                self.assertEqual(configs.find("ListConfiguration[@id='background']").get("defaultValue"), "0")
                self.assertEqual(
                    len(configs.findall("ListConfiguration[@id='background']/ListOption")),
                    3,
                )
                self.assertIsNone(configs.find("ListConfiguration[@id='colors']"))
                self.assertEqual(configs.find("ListConfiguration[@id='palette']").get("defaultValue"), "0")
                self.assertEqual(
                    len(configs.findall("ListConfiguration[@id='palette']/ListOption")),
                    5,
                )
                self.assertEqual(configs.find("ListConfiguration[@id='format']").get("defaultValue"), "0")
                self.assertEqual(
                    len(configs.findall("ListConfiguration[@id='format']/ListOption")),
                    2,
                )


if __name__ == "__main__":
    unittest.main()
