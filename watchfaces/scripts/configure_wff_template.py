#!/usr/bin/env python3
"""Expand shared WFF template axes that need data-driven XML cloning.

The source templates keep one readable palette Scene option and clock subtree;
this script expands them into the additional palette and time-format variants
when baking a face's watchface.xml.
"""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def expand_palettes(xml: str) -> str:
    scene_start = xml.index("<Scene")
    config_start = xml.index('<ListConfiguration id="palette">', scene_start)
    config_end = xml.index("</ListConfiguration>", config_start)
    config = xml[config_start:config_end]
    match = re.search(r'<ListOption id="2">.*?</ListOption>', config, re.DOTALL)
    if not match:
        raise ValueError("palette Scene option id=2 not found")

    additions = []
    for palette_id in (3, 4):
        option = match.group(0)
        option = option.replace('<ListOption id="2">', f'<ListOption id="{palette_id}">', 1)
        # Group names end in `_p<index>` (not `_2`), so rename them explicitly.
        option = option.replace('name="genart_p2"', f'name="genart_p{palette_id}"', 1)
        option = re.sub(r'_2(?=[" ])', f'_{palette_id}', option)
        additions.append(option)

    config = config[:match.end()] + "\n" + "\n".join(additions) + config[match.end():]
    return xml[:config_start] + config + xml[config_end:]


def expand_time_formats(xml: str) -> str:
    clock_pattern = re.compile(r'<DigitalClock\b[^>]*>.*?</DigitalClock>', re.DOTALL)
    clocks = list(clock_pattern.finditer(xml))
    if not clocks:
        raise ValueError("no DigitalClock elements found")

    formats = ((0, "SYNC_TO_DEVICE", "device"), (1, "12", "12"), (2, "24", "24"))
    for index, match in reversed(list(enumerate(clocks))):
        clock = match.group(0)
        alternatives = []
        for option_id, hour_format, suffix in formats:
            formatted_clock = re.sub(
                r'hourFormat="(?:SYNC_TO_DEVICE|12|24)"',
                f'hourFormat="{hour_format}"',
                clock,
            )
            if 'hourFormat="' not in formatted_clock:
                formatted_clock = formatted_clock.replace(
                    '<TimeText ', f'<TimeText hourFormat="{hour_format}" ',
                )
            alternatives.append(
                # WFF XSD requires a non-empty, unique name on every Group.
                f'<Group x="0" y="0" width="450" height="450" name="time_format_{index}_{option_id}">\n'
                f'  <Transform target="alpha" value="([CONFIGURATION.timeFormat] == {option_id} ? 255 : 0)" />\n'
                f'  {formatted_clock}\n'
                f'</Group>'
            )
        xml = xml[:match.start()] + "\n".join(alternatives) + xml[match.end():]
    return xml


def validate_group_names(root: ET.Element) -> None:
    """WFF XSD requires every Group to have a unique, non-empty name."""
    names = [group.get("name") for group in root.iter("Group")]
    missing = names.count(None) + names.count("")
    if missing:
        raise ValueError(f"{missing} Group element(s) missing a name")
    duplicates = {name for name in names if names.count(name) > 1}
    if duplicates:
        raise ValueError(f"duplicate Group name(s): {sorted(duplicates)}")


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: configure_wff_template.py <watchface.xml>")
    path = Path(sys.argv[1])
    xml = expand_time_formats(expand_palettes(path.read_text()))
    validate_group_names(ET.fromstring(xml))
    path.write_text(xml)


if __name__ == "__main__":
    main()
