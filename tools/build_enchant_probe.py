#!/usr/bin/env python3
"""Build isolated native-loot enchantment probes for Minecraft 26.3."""
import json
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "data" / "rims_probe" / "loot_table" / "enchant"
COUNT_WEIGHTS = (3, 3, 2, 2, 1)
PROBES = {
    "sword": (
        "minecraft:iron_sword",
        (
            "fire_aspect", "knockback", "sharpness",
            "unbreaking", "vanishing_curse",
        ),
    ),
    "helmet": (
        "minecraft:iron_helmet",
        (
            "aqua_affinity", "binding_curse", "blast_protection",
            "fire_protection", "projectile_protection",
            "protection", "respiration", "thorns", "unbreaking",
            "vanishing_curse",
        ),
    ),
    "pickaxe": (
        "minecraft:iron_pickaxe",
        (
            "efficiency", "fortune", "silk_touch",
            "unbreaking", "vanishing_curse", "sharpness", "knockback",
            "fire_aspect",
        ),
    ),
}


def build_table(item, enchantments):
    options = ["minecraft:" + enchantment for enchantment in enchantments]
    entries = []
    for count, weight in enumerate(COUNT_WEIGHTS, start=1):
        modifier = [
            {
                "type": "minecraft:enchant_randomly",
                "options": options,
                "only_compatible": False,
            }
            for _ in range(count)
        ]
        modifier.append({
            "type": "minecraft:set_enchantments",
            "enchantments": {"minecraft:mending": 1},
            "add": True,
        })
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
    for name, (item, enchantments) in PROBES.items():
        path = OUT / (name + ".json")
        path.write_text(
            json.dumps(build_table(item, enchantments), ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8",
            newline="\n",
        )
    print("generated " + str(len(PROBES)) + " isolated enchantment probes")


if __name__ == "__main__":
    main()
