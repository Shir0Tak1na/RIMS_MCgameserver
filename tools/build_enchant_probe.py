#!/usr/bin/env python3
"""Regenerate the three probe tables that exercise the pack's shared samplers."""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
if str(Path(__file__).resolve().parent) not in sys.path:
    sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_loot import (
    ENCHANT_COUNT_WEIGHTS,
    enchant_modifier_id,
)

OUT = ROOT / "data" / "rims_probe" / "loot_table" / "enchant"
PROBES = {
    "sword": ("minecraft:iron_sword", "sword"),
    "helmet": ("minecraft:iron_helmet", "helmet"),
    "pickaxe": ("minecraft:iron_pickaxe", "pickaxe"),
}


def build_table(item, cls):
    entries = []
    for count, weight in enumerate(ENCHANT_COUNT_WEIGHTS, start=1):
        modifier = [
            {
                "type": "minecraft:sequence",
                "functions": [enchant_modifier_id(cls, count)],
            },
            {
                "type": "minecraft:set_enchantments",
                "enchantments": {"minecraft:mending": 1},
                "add": True,
            },
        ]
        entries.append({
            "type": "minecraft:item",
            "name": item,
            "weight": weight,
            "modifier": modifier,
        })
    return {
        "type": "minecraft:generic",
        "pools": [{"rolls": 1, "entries": entries}],
    }


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (item, cls) in PROBES.items():
        path = OUT / (name + ".json")
        path.write_text(
            json.dumps(build_table(item, cls), ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8",
            newline="\n",
        )
    print("generated " + str(len(PROBES)) + " shared-sampler enchantment probes")


if __name__ == "__main__":
    main()
