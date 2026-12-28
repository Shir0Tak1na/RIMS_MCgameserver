#!/usr/bin/env python3
"""Independent semantic checker for the redesigned PUBB loot tables.

Run from the repository root:  python tools/check_loot.py .
or point it at the repository: python tools/check_loot.py /path/to/repo

This file deliberately imports NOTHING from build_loot.  The locked design
metadata is read from loot_source/pubb/categories.json and rarity.json, while
the generator-only design constants (tables, weights, rolls, counts, lists)
are declared independently below.  Static item templates are read from
data/pubb/loot_table/{artifact,food,item,tainted}; the legacy fire-kelp item
is reconstructed from its pinned recipe record.

Checks cover all data-pack integer random providers, the static quantity
families, and the generated static files: all offer/tint/tier/roll/draw
tables, the four pubb compatibility roots, the three opencase roots, artifact.json
and artifact/lamp.json.  It also rebuilds, without importing the generator, the
deterministic lamp runtime files and tables. Native loot functions apply
equipment enchantments before items enter containers; runtime processing is
retained only for the lamp.

Capacity: the 27-slot shulker box remains a SOFT observation for ordinary bulk
gifts and vanilla may discard stacks beyond its slots. The airdrop guarantee is
a HARD capacity proof over the native draw table: one artifact roll, one metal
stack, and five distinct supply categories at 3 stacks each plus material up to 12 always fit.
There is no placement-time insert/replacement; LootTable.fill can never lose
the artifact because the complete worst-case stack bound is <= 27.  Warnings do
not fail the checker.  Hard assertions also cover unstackable entry quantities
(soups 1..2, cake 1, enchanted gapple outside carepackage 1 and inside 1..3)
and the independent expected tables.
"""
from pathlib import Path
from collections import defaultdict
from fractions import Fraction
from math import factorial, gcd, lcm
import copy, hashlib, json, math, re, sys
from itertools import combinations, product

ERRS = []
WARNINGS = []
STATS = {}
WEIGHT_AUDITS = []
ONE_SLOT_LIMIT = 27

# ---------------------------------------------------------------------------
# Locked metadata.  Required new rarity spelling is asserted independently:
#   category infinite -> english "Infinite"; rarity iridescent -> "IRIDESCENT".
# ---------------------------------------------------------------------------
RARE_REQUIRED = ("rare", "epic", "legendary", "artifact", "legacy", "iridescent")
CAT_REQUIRED = ("weapon", "armor", "tool", "tactic", "material", "block",
                "food", "ammo", "potion", "artifact", "infinite")

# Outer category weights (percent, each row sums to 100).
OUTER = {
    "rare": {"weapon": 9, "armor": 10, "tool": 16, "tactic": 11, "material": 7, "block": 12, "food": 15, "ammo": 12, "potion": 8},
    "epic": {"weapon": 6, "armor": 13, "tool": 13, "tactic": 16, "material": 10, "block": 10, "food": 9, "ammo": 7, "potion": 16},
    "legendary": {"weapon": 6, "armor": 11, "tool": 9, "tactic": 16, "material": 20, "block": 16, "food": 10, "ammo": 5, "potion": 7},
}
CATEGORY_DRAWS = {"rare": 12, "epic": 14, "legendary": 16}
TIERS = ("rare", "epic", "legendary")
ALL_CATEGORIES = list(OUTER["rare"].keys())
GENERATED_TIERS = TIERS + ("carepackage",)
ROCKETS = ["firework_crossbow", "ext_rocket_blast", "ext_rocket_cluster", "ext_rocket_cobweb",
           "ext_rocket_emt", "ext_rocket_impact", "ext_rocket_pearl", "ext_rocket_purge"]
MATS_PREFIX = {"wood": "wooden", "stone": "stone", "copper": "copper", "iron": "iron", "gold": "golden",
               "diamond": "diamond", "netherite": "netherite", "leather": "leather", "chainmail": "chainmail"}
MATERIAL_TINT_BASES = ["feather", "stick", "string", "flint", "leather", "coal", "paper", "charcoal",
                       "clay_ball", "brick", "gunpowder", "redstone", "book", "quartz", "slime_ball", "amethyst_shard"]
FORBIDDEN_ENCHANTMENTS = {
    "minecraft:looting", "minecraft:bane_of_arthropods",
    "minecraft:smite", "minecraft:sweeping_edge",
}
DURABLE_ITEM_NAMES = {
    "bow", "crossbow", "trident", "mace", "shield", "shears",
    "fishing_rod", "flint_and_steel", "elytra", "brush",
    "carrot_on_a_stick", "warped_fungus_on_a_stick",
}
DURABLE_ITEM_SUFFIXES = (
    "_sword", "_spear", "_axe", "_pickaxe", "_shovel", "_hoe",
    "_helmet", "_chestplate", "_leggings", "_boots",
)

# Owned generated files: redesigned tables, integer-random helpers, aliases and compatibility roots.
ALIASES = [("pubb", old, target) for old, target in
           zip(("poor", "medium", "rich", "care_package"), ("pubb:draw/rare", "pubb:draw/epic", "pubb:draw/legendary", "pubb:draw/carepackage"))] + \
          [("opencase", old, target) for old, target in
           zip(("poor", "medium", "rich"), ("pubb:draw/rare", "pubb:draw/epic", "pubb:draw/legendary"))]
OWNED_GENERATED_DIRS = ("tier", "offer", "draw", "roll", "tint", "internal")
OWNED_ITEM_MODIFIER_DIR = "pubb/item_modifier"
COMPAT_REL = ("pubb/loot_table/artifact.json", "pubb/loot_table/artifact/lamp.json")
# Retired output locations (including the old gift tree and old flat tint filenames).
STALE_PATHS = ["pubb/loot_table/legacy.json", "pubb/loot_table/bonus.json", "pubb/loot_table/bonus",
               "pubb/loot_table/materials", "pubb/loot_table/cocktails.json", "pubb/loot_table/cocktails",
               "pubb/loot_table/artifact_reduced.json", "pubb/loot_table/tactical.json", "pubb/loot_table/not_today.json",
               "pubb/loot_table/gift"]
EXPECTED_GENERATED_COUNT = None


def reset_state():
    ERRS.clear(); WARNINGS.clear(); STATS.clear(); WEIGHT_AUDITS.clear()


def load(p):
    return json.loads(Path(p).read_text(encoding="utf-8"))


def dump(o):
    # Mirror the generator compact machine-output format.
    return json.dumps(o, ensure_ascii=False, separators=(",", ":")) + "\n"


def fail(msg):
    ERRS.append(str(msg))


def warn(msg):
    WARNINGS.append(str(msg))


def short(s):
    return s.split(":", 1)[-1] if isinstance(s, str) else s


def mods(e):
    m = e.get("modifier", e.get("functions", []))
    return m if isinstance(m, list) else [m]


def mtype(m):
    return short(m.get("type", m.get("function")))


def setmods(e, ms):
    e.pop("functions", None)
    if ms:
        e["modifier"] = ms
    else:
        e.pop("modifier", None)


def set_component(e, name, value):
    ms = mods(e)
    sc = next((m for m in ms if mtype(m) == "set_components"), None)
    if sc is None:
        sc = {"type": "minecraft:set_components", "components": {}}
        ms.append(sc)
    sc.setdefault("components", {})[name] = copy.deepcopy(value)
    setmods(e, ms)


def item_components(e):
    result = {}
    for modifier in mods(e):
        if mtype(modifier) != "set_components":
            continue
        for key, value in modifier.get("components", {}).items():
            result[short(key)] = value
    return result


def is_durable_item(e):
    name = e.get("name")
    if not isinstance(name, str):
        return False
    components = item_components(e)
    if "unbreakable" in components:
        return False
    if "max_damage" in components:
        value = components["max_damage"]
        return not isinstance(value, (int, float)) or value > 0
    if not name.startswith("minecraft:"):
        return False
    base = short(name)
    return base in DURABLE_ITEM_NAMES or base.endswith(DURABLE_ITEM_SUFFIXES)


def durability_modifiers():
    return [
        {"type": "minecraft:set_damage",
         "damage": {"type": "minecraft:uniform", "min": 0.05, "max": 0.95}},
        {"type": "minecraft:set_enchantments",
         "enchantments": {"minecraft:mending": 1}, "add": True},
    ]


def apply_durability_modifiers(e):
    ms = []
    for modifier in mods(e):
        if mtype(modifier) == "set_damage":
            continue
        if mtype(modifier) == "set_enchantments":
            enchantments = modifier.get("enchantments")
            if isinstance(enchantments, dict):
                modifier["enchantments"] = {
                    key: value for key, value in enchantments.items()
                    if short(key) != "mending"
                }
                if not modifier["enchantments"]:
                    continue
        elif mtype(modifier) == "set_components":
            for key, value in modifier.get("components", {}).items():
                if short(key) not in ("enchantments", "stored_enchantments") or not isinstance(value, dict):
                    continue
                levels = value.get("levels")
                if isinstance(levels, dict):
                    value["levels"] = {ench: level for ench, level in levels.items()
                                       if short(ench) != "mending"}
                else:
                    modifier["components"][key] = {
                        ench: level for ench, level in value.items()
                        if short(ench) != "mending"
                    }
        ms.append(modifier)
    ms.extend(durability_modifiers())
    setmods(e, ms)


def strip_forbidden_enchantments(node):
    if isinstance(node, dict):
        if node.get("type") == "minecraft:item":
            cleaned = []
            for modifier in mods(node):
                kind = mtype(modifier)
                if kind == "set_enchantments":
                    enchantments = modifier.get("enchantments")
                    if isinstance(enchantments, dict):
                        modifier["enchantments"] = {
                            key: value for key, value in enchantments.items()
                            if "minecraft:" + short(key) not in FORBIDDEN_ENCHANTMENTS
                        }
                        if not modifier["enchantments"]:
                            continue
                elif kind == "set_components":
                    for key, value in modifier.get("components", {}).items():
                        if short(key) not in ("enchantments", "stored_enchantments") or not isinstance(value, dict):
                            continue
                        levels = value.get("levels")
                        if isinstance(levels, dict):
                            value["levels"] = {
                                ench: level for ench, level in levels.items()
                                if "minecraft:" + short(ench) not in FORBIDDEN_ENCHANTMENTS
                            }
                        else:
                            modifier["components"][key] = {
                                ench: level for ench, level in value.items()
                                if "minecraft:" + short(ench) not in FORBIDDEN_ENCHANTMENTS
                            }
                elif kind in ("enchant_randomly", "enchant_with_levels"):
                    options = modifier.get("options")
                    if options is None:
                        continue
                    modifier["options"] = [
                        option for option in options
                        if "minecraft:" + short(option) not in FORBIDDEN_ENCHANTMENTS
                    ]
                    if not modifier["options"]:
                        continue
                cleaned.append(modifier)
            setmods(node, cleaned)
        for value in node.values():
            strip_forbidden_enchantments(value)
    elif isinstance(node, list):
        for value in node:
            strip_forbidden_enchantments(value)


# ---- independent stamp/entry helpers (same vocabulary as the locked design) ----
def stamp(entry, rarity, category, rare, cats):
    e = copy.deepcopy(entry)
    e.pop("weight", None)
    e.pop("quality", None)
    ms = mods(e)
    sc = next((m for m in ms if mtype(m) == "set_components"), None)
    if sc is None:
        sc = {"type": "minecraft:set_components", "components": {}}
        ms.append(sc)
    cs = sc.setdefault("components", {})
    k = next((k for k in cs if short(k) == "lore"), "minecraft:lore")
    old = cs.get(k, [])
    if isinstance(old, dict):
        old = [old]
    if isinstance(old, str):
        old = [{"text": old, "italic": False}]
    old = copy.deepcopy(old) if isinstance(old, list) else []
    c = cats[category]
    if rarity is not None:
        r = rare[rarity]
        old.append({"text": f"{r['english']} | {r['chinese']}", "color": r["color"], "bold": True, "italic": False})
    old.append({"text": c.get("label", f"{c['english']} | {c['chinese']}"), "color": c.get("color", "#AAAAAA"), "bold": False, "italic": False})
    cs[k] = old
    setmods(e, ms)
    if rarity not in ("artifact", "legacy") and is_durable_item(e):
        apply_durability_modifiers(e)
    return e


def read_stock(id):
    rel = id.split(":", 1)[1] + ".json"
    raw = load(LT / rel)
    pools = raw.get("pools", [])
    assert len(pools) == 1, id
    es = pools[0].get("entries", [])
    assert len(es) == 1, (id, "expected one stock entry")
    e = copy.deepcopy(es[0])
    assert e.get("type") == "minecraft:item", id
    e.pop("weight", None)
    e.pop("quality", None)
    ks = [m for m in mods(e) if mtype(m) != "set_count"]
    setmods(e, ks)
    return e


def read_stock_variants(id):
    rel = id.split(":", 1)[1] + ".json"
    raw = load(LT / rel)
    pools = raw.get("pools", [])
    assert len(pools) == 1, id
    entries = pools[0].get("entries", [])
    assert entries and all(e.get("type") == "minecraft:item" for e in entries), id
    variants = []
    for source in entries:
        e = copy.deepcopy(source)
        e.pop("quality", None)
        variants.append(e)
    return variants


def count_spec(count):
    if isinstance(count, dict):
        return copy.deepcopy(count)
    if isinstance(count, (tuple, list)):
        return {"type": "minecraft:uniform", "min": count[0], "max": count[1]}
    return count


def with_count(entry, count):
    if count is None or count == 1:
        return entry
    ms = mods(entry)
    ms.append({"type": "minecraft:set_count", "count": count_spec(count)})
    setmods(entry, ms)
    return entry


def fresh_item(item, rarity, category, *, count=None, components=None, weight=None):
    item_id = item if ":" in item else "minecraft:" + item
    e = {"type": "minecraft:item", "name": item_id,
         "modifier": [{"type": "minecraft:set_components", "components": copy.deepcopy(components or {})}]}
    e = stamp(e, rarity, category, RARE, CATS)
    if count is not None:
        with_count(e, count)
    if weight is not None:
        e["weight"] = weight
    return e


WEIGHT_SUM_LIMIT = 1_000_000_000
WEIGHT_QUANTIZE_TOTAL = 1_000_000


def normalize_entries(entries):
    assert entries, "empty weighted entry list"
    fs = [Fraction(e.get("weight", 1)) for e in entries]
    assert all(f > 0 for f in fs), "weights must be positive"
    scale = lcm(*(f.denominator for f in fs))
    iw = [int(f * scale) for f in fs]
    g = gcd(*iw)
    assert g > 0, iw
    iw = [w // g for w in iw]
    if sum(iw) > WEIGHT_SUM_LIMIT:
        total_f = sum(fs)
        target = WEIGHT_QUANTIZE_TOTAL
        raw = [f * target / total_f for f in fs]
        iw = []
        for value in raw:
            whole, remainder = divmod(value.numerator, value.denominator)
            iw.append(max(1, whole + int(2 * remainder >= value.denominator)))
        g = gcd(*iw)
        iw = [w // g for w in iw]
        # Keep the pre-quantization design fractions so the checker can
        # independently bound the rounding error of the emitted weights.
        WEIGHT_AUDITS.append((list(fs), list(iw)))
    for e, w in zip(entries, iw):
        e["weight"] = w
    return entries


def normalize_high_precision_entries(entries):
    fs = [Fraction(e.get("weight", 1)) for e in entries]
    target = 100_000_000
    total = sum(fs)
    weights = []
    for fraction in fs:
        value = fraction * target / total
        whole, remainder = divmod(value.numerator, value.denominator)
        weights.append(max(1, whole + int(2 * remainder >= value.denominator)))
    divisor = gcd(*weights)
    weights = [weight // divisor for weight in weights]
    WEIGHT_AUDITS.append((fs, weights))
    for entry, weight in zip(entries, weights):
        entry["weight"] = weight
    return entries


def as_ref(id, weight=None, quality=None):
    e = {"type": "minecraft:loot_table", "value": id}
    if weight is not None:
        e["weight"] = weight
    if quality is not None:
        e["quality"] = quality
    return e


def rolls_spec(rolls):
    if isinstance(rolls, (tuple, list)):
        return {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]}
    return copy.deepcopy(rolls)


def rawwith(entries, rolls):
    return {"type": "minecraft:generic", "pools": [{"rolls": rolls_spec(rolls), "entries": normalize_entries(entries)}]}


def make_offer(entries):
    return rawwith(entries, 1)


def add_empty_probability(obj, probability=Fraction(15, 100)):
    """Independently add one empty result with the requested pool probability."""
    for pool in obj.get("pools", []):
        entries = pool.get("entries", [])
        total = sum(Fraction(entry.get("weight", 1)) for entry in entries)
        entries.append({"type": "minecraft:empty", "weight": total * probability / (1 - probability)})
        pool["entries"] = normalize_entries(entries)
    return obj


def item_base_name(e):
    return short(e["name"])


# ---------------------------------------------------------------------------
# Independent builders for generated loot tables.
# ---------------------------------------------------------------------------
ENCHANT_COUNT_WEIGHTS = (5, 4, 3, 2, 1)
ENCHANT_MARKER = "minecraft:lure"
ENCHANT_MUTUALLY_EXCLUSIVE = {
    "trident": ("channeling", "loyalty", "riptide"),
}


def enchant_slots(cls):
    names = RT_ENCHANT_CLASSES[cls]
    exclusive = ENCHANT_MUTUALLY_EXCLUSIVE.get(cls)
    if exclusive:
        return [exclusive] + [(name,) for name in names if name not in exclusive]
    return [(name,) for name in names]


def enchant_count(cls, requested):
    return min(requested, len(enchant_slots(cls)))


def enchant_state_filter(count):
    return {
        "predicates": {
            "minecraft:enchantments": [{
                "enchantments": ENCHANT_MARKER,
                "levels": {"min": count + 1, "max": count + 1},
            }],
        },
    }


def enchant_clear_marker():
    return {
        "type": "minecraft:set_enchantments",
        "enchantments": {ENCHANT_MARKER: 0},
        "add": False,
    }


def enchant_init_marker():
    return {
        "type": "minecraft:set_enchantments",
        "enchantments": {ENCHANT_MARKER: 1},
        "add": False,
    }


def enchant_sampler(cls, requested):
    slots = enchant_slots(cls)
    k = enchant_count(cls, requested)
    total = len(slots)
    modifiers = [enchant_init_marker()]
    for index, slot in enumerate(slots):
        remaining = total - index
        low = max(0, k - remaining)
        high = min(k - 1, index)
        for selected in range(low, high + 1):
            modifiers.append({
                "type": "minecraft:filtered",
                "item_filter": enchant_state_filter(selected),
                "on_pass": {
                    "type": "minecraft:sequence",
                    "conditions": [{
                        "condition": "minecraft:random_chance",
                        "chance": float(Fraction(k - selected, remaining)),
                    }],
                    "functions": [
                        {
                            "type": "minecraft:enchant_randomly",
                            "options": ["minecraft:" + name for name in slot],
                            "only_compatible": False,
                        },
                        {
                            "type": "minecraft:set_enchantments",
                            "enchantments": {ENCHANT_MARKER: 1},
                            "add": True,
                        },
                    ],
                },
            })
    modifiers.append(enchant_clear_marker())
    return {"type": "minecraft:sequence", "functions": modifiers}


def enchant_modifier_id(cls, requested):
    return "pubb:enchant/" + cls + "/" + str(enchant_count(cls, requested))


def build_enchant_modifiers():
    out = {}
    for cls in RT_ENCHANT_CLASSES:
        for requested in range(1, len(ENCHANT_COUNT_WEIGHTS) + 1):
            k = enchant_count(cls, requested)
            out["item_modifier/enchant/" + cls + "/" + str(k)] = enchant_sampler(cls, k)
    return out


def enchantment_variants(entry, cls, weight):
    base_modifiers = mods(entry)
    mending = [
        modifier for modifier in base_modifiers
        if mtype(modifier) == "set_enchantments"
        and modifier.get("add") is True
        and modifier.get("enchantments") == {"minecraft:mending": 1}
    ]
    assert len(mending) == 1, (cls, entry)
    retained = [modifier for modifier in base_modifiers if modifier not in mending]
    variants = []
    for count, count_weight in enumerate(ENCHANT_COUNT_WEIGHTS, start=1):
        variant = copy.deepcopy(entry)
        modifiers = copy.deepcopy(retained)
        modifiers.append({
            "type": "minecraft:sequence",
            "functions": [enchant_modifier_id(cls, count)],
        })
        modifiers.append(copy.deepcopy(mending[0]))
        setmods(variant, modifiers)
        variant["weight"] = Fraction(weight) * Fraction(count_weight, sum(ENCHANT_COUNT_WEIGHTS))
        variants.append(variant)
    return variants


def add_enchanted_entry(entries, item, rarity, category, cls, weight):
    entries.extend(enchantment_variants(fresh_item(item, rarity, category), cls, weight))


def build_weapon(tier, care=False):
    entries = []
    if not care:
        for name in ROCKETS:
            e = stamp(read_stock("pubb:item/" + name), tier, "weapon", RARE, CATS)
            e["weight"] = Fraction(5, 100 * len(ROCKETS))
            entries.append(e)
    add_enchanted_entry(entries, "bow", tier, "weapon", "bow", Fraction(7, 100) * Fraction(2, 3))
    add_enchanted_entry(entries, "crossbow", tier, "weapon", "crossbow", Fraction(7, 100) * Fraction(1, 3))
    mat_share = {
        "rare": {"wood": Fraction(3, 11), "gold": Fraction(3, 11), "stone": Fraction(2, 11), "copper": Fraction(2, 11), "iron": Fraction(1, 11)},
        "epic": {"stone": Fraction(2, 7), "iron": Fraction(4, 7), "diamond": Fraction(1, 7)},
        "legendary": {"iron": Fraction(14, 22), "diamond": Fraction(7, 22), "netherite": Fraction(1, 22)},
    }[tier]
    for mat, share in mat_share.items():
        if mat == "diamond" and tier in ("epic", "legendary"):
            subtype = {"sword": Fraction(2, 5), "melee_spear": Fraction(1, 5), "trident": Fraction(1, 5), "mace": Fraction(1, 5)}
        else:
            subtype = {"sword": Fraction(2, 3), "melee_spear": Fraction(1, 3)}
        for cls, subshare in subtype.items():
            if cls == "sword":
                item = MATS_PREFIX[mat] + "_sword"
            elif cls == "melee_spear":
                item = MATS_PREFIX[mat] + "_spear"
            elif cls == "trident":
                item = "trident"
            else:
                item = "mace"
            add_enchanted_entry(entries, item, tier, "weapon", cls, Fraction(88, 100) * share * subshare)
    if not care:
        assert sum(Fraction(e.get("weight", 1)) for e in entries) == 1, tier
    return make_offer(entries)


def build_armor(tier):
    entries = []
    add_enchanted_entry(entries, "shield", tier, "armor", "shield", Fraction(8, 100))
    shares = {
        "rare": {"leather": Fraction(2, 6), "copper": Fraction(2, 6), "gold": Fraction(1, 6), "iron": Fraction(1, 6)},
        "epic": {"copper": Fraction(2, 11), "iron": Fraction(5, 11), "chainmail": Fraction(3, 11), "diamond": Fraction(1, 11)},
        "legendary": {"iron": Fraction(6, 30), "chainmail": Fraction(15, 30), "diamond": Fraction(8, 30), "netherite": Fraction(1, 30)},
    }[tier]
    for mat, share in shares.items():
        for piece, cls in (("helmet", "helmet"), ("chestplate", "chestplate"), ("leggings", "leggings"), ("boots", "boots")):
            item = MATS_PREFIX[mat] + "_" + piece
            add_enchanted_entry(entries, item, tier, "armor", cls, Fraction(92, 100) * share * Fraction(1, 4))
    return make_offer(entries)


def build_tool(tier):
    entries = []
    add_enchanted_entry(entries, "shears", tier, "tool", "shears", Fraction(1, 15))
    shares = {
        "rare": {"wood": Fraction(1, 3), "stone": Fraction(1, 6), "copper": Fraction(1, 6), "gold": Fraction(1, 6), "iron": Fraction(1, 6)},
        "epic": {"stone": Fraction(1, 11), "copper": Fraction(1, 11), "diamond": Fraction(1, 11), "gold": Fraction(4, 11), "iron": Fraction(4, 11)},
        "legendary": {"gold": Fraction(7, 20), "iron": Fraction(7, 20), "diamond": Fraction(4, 15), "netherite": Fraction(1, 30)},
    }[tier]
    for typ, tw in (("axe", 3), ("pickaxe", 5), ("shovel", 5), ("hoe", 1)):
        for mat, share in shares.items():
            item = MATS_PREFIX[mat] + "_" + typ
            add_enchanted_entry(entries, item, tier, "tool", typ, Fraction(tw, 15) * share)
    return make_offer(entries)


def tactic_groups():
    return [
        {"key": "protection", "items": ["rescue_platform", "wall_brick", "milk_bucket", "bucket", "water_bucket", "cod_bucket", "salmon_bucket", "axolotl_bucket", "powder_snow_bucket"], "inf": ["milk", "snow", "water"], "weights": {"rare": 5, "epic": 3, "legendary": 3}},
        {"key": "utility", "items": ["paving_egg", "oak_boat", "birch_boat", "ladder", "fishing_rod", "flint_and_steel", "grow_mushroom", "shrink_mushroom"], "inf": ["boat", "ladder", "wind_charge"], "weights": {"rare": 3, "epic": 5, "legendary": 3}},
        {"key": "offense", "items": ["tnt", "throwable_tnt", "throwable_fire_charge", "pufferfish_bucket", "lava_bucket", "fishing_rod", "flint_and_steel", "wanted_poster"], "inf": ["lava"], "weights": {"rare": 3, "epic": 3, "legendary": 5}},
        {"key": "rare", "items": ["ender_pearl", "tracking_pointer"], "inf": [], "weights": {"rare": 2, "epic": 2, "legendary": 4}},
        {"key": "traps", "items": ["trap_mine", "trap_pit", "trap_reveal", "trap_status"], "inf": ["web"], "weights": {"rare": 2, "epic": 2, "legendary": 2}},
    ]


def tactic_variants(tier, name):
    if name == "tnt":
        return [(1, Fraction(1, 2)), ((1, 16), Fraction(1, 2))]
    if name == "throwable_fire_charge":
        return [(1, Fraction(1, 2)), ((1, 8), Fraction(1, 2))] if tier != "legendary" else [(1, 1)]
    if name == "ender_pearl":
        if tier == "rare":
            return [(1, Fraction(1, 3)), ((1, 4), Fraction(2, 3))]
        return [(1, Fraction(1, 2)), ((1, 4), Fraction(1, 2))] if tier == "epic" else [((1, 4), 1)]
    if name == "ladder":
        return [((1, 16), 1)]
    return [(1, 1)]


def tactic_item(tier, name, count=None):
    sid = "pubb:item/" + name
    if (LT / "item" / (name + ".json")).exists():
        e = stamp(read_stock(sid), tier, "tactic", RARE, CATS)
    else:
        e = fresh_item(name, tier, "tactic")
    return with_count(e, count)


def tactic_weight_scale(name):
    return Fraction(1, 5) if (LT / "item" / (name + ".json")).exists() else Fraction(1)


def mark_tactic(entry):
    """Independently reproduce the tactic provenance mark expected by the lamp."""
    sc = next(m for m in mods(entry) if mtype(m) == "set_components")
    cs = sc.setdefault("components", {})
    data = {}
    for k in [k for k in cs if short(k) == "custom_data"]:
        part = cs[k]
        if not isinstance(part, dict):
            raise ValueError("tactic custom data is not a compound: " + repr(k))
        data.update(part)
        del cs[k]
    data["pubb_tactic"] = 1
    cs["minecraft:custom_data"] = data
    return entry


def build_tactic(tier):
    entries = []
    for g in tactic_groups():
        total = Fraction(sum(g["weights"].values()))
        gs = Fraction(g["weights"][tier], 1) / total
        units = sum((tactic_weight_scale(name) for name in g["items"]), Fraction(0)) \
            + Fraction(len(g["inf"]), 50)
        for name in g["items"]:
            for count, subw in tactic_variants(tier, name):
                e = mark_tactic(tactic_item(tier, name, count))
                e["weight"] = gs * subw * tactic_weight_scale(name) / units
                entries.append(e)
        for inf in g["inf"]:
            # The canonical infinite template already has its labels; see
            # check_infinite_classification for the independent assertion.
            e = mark_tactic(read_stock("pubb:artifact/infinite/" + inf))
            e["weight"] = gs * Fraction(1, 50) / units
            entries.append(e)
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": normalize_high_precision_entries(entries)}
    ]}


# Non-metal raw material pools: one plain weighted pool per tier.
# Airdrop material keeps legendary weights but is capped at 8 rolls.
CARE_MATERIAL_ROLLS = 8
MATERIAL_POOLS = {
    "rare": {"rolls": 4, "normal": 9, "iridescent": 1, "empty": 96},
    "epic": {"rolls": 8, "normal": 81, "iridescent": 9, "empty": 1120},
    "legendary": {"rolls": 12, "normal": 117, "iridescent": 13, "empty": 1760},
}


def material_iridescent_item(base):
    templates = []
    for template in read_stock_variants("pubb:tainted/" + base):
        t = stamp(template, "iridescent", "material", RARE, CATS)
        setmods(t, [m for m in mods(t) if mtype(m) != "set_count"])
        t.pop("weight", None)
        t.pop("quality", None)
        templates.append(t)
    assert len({json.dumps(t, sort_keys=True, ensure_ascii=False) for t in templates}) == 1, base
    return templates[0]


def build_material(tier, care=False):
    if care:
        tier = "legendary"
    profile = MATERIAL_POOLS[tier]
    rolls = CARE_MATERIAL_ROLLS if care else profile["rolls"]
    entries = []
    for base in MATERIAL_TINT_BASES:
        entries.append(fresh_item(base, tier, "material", weight=profile["normal"]))
        tainted = material_iridescent_item(base)
        tainted["weight"] = profile["iridescent"]
        entries.append(tainted)
    entries.append({"type": "minecraft:empty", "weight": profile["empty"]})
    return {"type": "minecraft:generic", "pools": [{"rolls": rolls, "entries": normalize_entries(entries)}]}


BLOCK_GROUPS = {
    "shovel": {
        "normal": ["clay", "coarse_dirt", "dirt", "grass_block", "gravel", "mud", "mycelium", "podzol", "red_sand", "rooted_dirt", "sand", "snow_block", "soul_sand", "soul_soil"],
        "infinite": {"soul_sand": "b23", "gravel": "b25", "white_concrete_powder": "b26", "dirt": "b4", "sand": "b5"},
    },
    "axe": {
        "normal": ["acacia_log", "acacia_planks", "bamboo_block", "bamboo_mosaic", "bamboo_planks", "barrel", "birch_log", "birch_planks", "bookshelf", "cartography_table", "cherry_log", "cherry_planks", "chest", "crafting_table", "crimson_planks", "crimson_stem", "dark_oak_log", "dark_oak_planks", "fletching_table", "jungle_log", "jungle_planks", "mangrove_log", "mangrove_planks", "oak_log", "oak_planks", "oak_slab", "oak_stairs", "pale_oak_log", "smithing_table", "spruce_log", "spruce_planks", "spruce_slab", "spruce_stairs", "warped_planks", "warped_stem"],
        "infinite": {"oak_stairs": "b14", "oak_slab": "b16", "oak_fence": "b18", "oak_planks": "b2", "oak_door": "b20", "oak_trapdoor": "b21", "oak_log": "b6", "crafting_table": "b9"},
    },
    "pickaxe": {
        "normal": ["amethyst_block", "andesite", "anvil", "basalt", "blackstone", "blackstone_slab", "blackstone_stairs", "bricks", "calcite", "chiseled_deepslate", "chiseled_stone_bricks", "cobbled_deepslate", "cobblestone", "cobblestone_slab", "cobblestone_stairs", "conduit", "cracked_stone_bricks", "crying_obsidian", "cut_copper_slab", "cut_copper_stairs", "dark_prismarine", "deepslate", "deepslate_brick_slab", "deepslate_brick_stairs", "deepslate_bricks", "deepslate_tile_slab", "deepslate_tile_stairs", "deepslate_tiles", "diorite", "enchanting_table", "end_stone", "end_stone_bricks", "gilded_blackstone", "granite", "gray_terracotta", "lantern", "magma_block", "mossy_cobblestone", "mossy_stone_bricks", "mud_bricks", "nether_bricks", "netherrack", "obsidian", "orange_terracotta", "polished_blackstone_slab", "polished_blackstone_stairs", "polished_deepslate", "prismarine", "purpur_block", "purpur_pillar", "quartz_block", "quartz_bricks", "quartz_slab", "quartz_stairs", "red_sandstone", "redstone_block", "respawn_anchor", "sandstone", "sandstone_slab", "sandstone_stairs", "smooth_basalt", "smooth_sandstone", "stone", "stone_brick_slab", "stone_brick_stairs", "stone_bricks", "terracotta", "tuff", "white_terracotta", "yellow_terracotta", "ancient_debris"],
        "infinite": {"cobblestone": "b1", "end_stone": "b11", "cobblestone_stairs": "b15", "cobblestone_slab": "b17", "cobblestone_wall": "b19", "redstone_block": "b22", "magma_block": "b24", "anvil": "b10", "enchanting_table": "b12", "crying_obsidian": "b13"},
    },
    "misc": {
        "normal": ["hay_block", "moss_block", "sculk_catalyst", "shroomlight", "sponge", "wet_sponge", "sculk", "beacon", "glass", "tinted_glass", "glowstone", "sea_lantern", "honey_block", "slime_block", "redstone_torch", "reinforced_deepslate", "scaffolding", "torch", "cobweb"] + [c + "_wool" for c in ("black", "blue", "brown", "cyan", "gray", "green", "light_gray", "lime", "magenta", "orange", "pink", "purple", "red", "white", "yellow")] + [c + "_cushion" for c in ("white", "gray", "black", "red", "magenta", "blue")],
        "infinite": {"tnt": "b27", "glass": "b3", "white_wool": "b7", "torch": "b8"},
    },
}
BLOCK_GROUP_ORDER = ("shovel", "axe", "pickaxe", "misc")
assert list(BLOCK_GROUPS) == list(BLOCK_GROUP_ORDER)
assert [len(BLOCK_GROUPS[k]["normal"]) for k in BLOCK_GROUP_ORDER] == [14, 35, 71, 40]
assert [len(BLOCK_GROUPS[k]["infinite"]) for k in BLOCK_GROUP_ORDER] == [5, 8, 10, 4]
assert {stem for group in BLOCK_GROUPS.values() for stem in group["infinite"].values()} == {f"b{i}" for i in range(1, 28)}
BLOCK_SHARES = {
    "rare": {"shovel": 3, "axe": 2, "pickaxe": 1, "misc": 1},
    "epic": {"shovel": 2, "axe": 3, "pickaxe": 2, "misc": 1},
    "legendary": {"shovel": 1, "axe": 3, "pickaxe": 3, "misc": 2},
}
BLOCK_NAMES = {name for group in BLOCK_GROUPS.values() for name in group["normal"]}
BLOCK_COUNT_RANGE = (1, 32)


def build_block_group(group):
    data = BLOCK_GROUPS[group]
    entries = []
    for name in data["normal"]:
        entries.append(fresh_item(name, None, "block", count=BLOCK_COUNT_RANGE, weight=1))
    for base, stem in data["infinite"].items():
        e = read_stock("pubb:artifact/infinite/" + stem)
        assert item_base_name(e) == base, (group, stem, base, item_base_name(e))
        e["weight"] = Fraction(1, 10)
        entries.append(e)
    return make_offer(entries)


def build_block(tier, care=False):
    if care:
        entries = []
        shares = BLOCK_SHARES[tier]
        total = sum(shares.values())
        for group in BLOCK_GROUP_ORDER:
            names = BLOCK_GROUPS[group]["normal"]
            each = Fraction(shares[group], total * len(names))
            for name in names:
                entries.append(fresh_item(name, "legendary", "block", count=BLOCK_COUNT_RANGE, weight=each))
        return make_offer(entries)
    return make_offer([as_ref("pubb:offer/block/" + group, share) for group, share in BLOCK_SHARES[tier].items()])


FOOD_GROUPS = {
    "T1": ["dried_kelp", "cookie", "cod", "salmon", "chicken", "mutton"],
    "T2": ["beef", "porkchop", "rabbit", "apple", "chorus_fruit", "honey_bottle", "cake"],
    "T3": ["bread", "baked_potato", "cooked_cod", "cooked_rabbit", "pumpkin_pie", "cooked_chicken", "beetroot_soup", "mushroom_stew", "suspicious_stew", "cooked_salmon", "cooked_mutton"],
    "T4": ["golden_apple", "enchanted_golden_apple", "golden_carrot", "cooked_beef", "cooked_porkchop", "rabbit_stew"],
}
FOOD_WEIGHTS = {"rare": [2, 6, 4, 1], "epic": [1, 3, 5, 2], "legendary": [0, 1, 3, 2]}
FOOD_KMAX = {"rare": [3, 4, 6, 8], "epic": [3, 4, 6, 8], "legendary": [3, 4, 6, 8]}
FOOD_GROUP_OF = {b: i for i, g in enumerate(FOOD_GROUPS.values()) for b in g}
FOOD_TINT_BASES = [b for g in FOOD_GROUPS.values() for b in g if b != "cake"]
FOOD_STATES = ("hearty", "odd", "quick")
FOOD_NONSTACK = {"beetroot_soup", "mushroom_stew", "suspicious_stew", "rabbit_stew"}
STEW_EFFECTS = [
    ("fire_resistance", 60), ("blindness", 220), ("saturation", 7), ("nausea", 140),
    ("jump_boost", 100), ("poison", 220), ("weakness", 140), ("regeneration", 140),
    ("night_vision", 100), ("wither", 140),
]


def food_plain_rarity(care):
    return "legendary" if care else None


def food_count(tier, base, care=False):
    if base in ("cake", "enchanted_golden_apple"):
        return 1
    if base in FOOD_NONSTACK:
        return 2
    return FOOD_KMAX[tier][FOOD_GROUP_OF[base]]


def soup_clone(entry, effect):
    out = copy.deepcopy(entry)
    set_component(out, "minecraft:suspicious_stew_effects", [{"id": "minecraft:" + effect[0], "duration": effect[1]}])
    return out


def build_tint_food(tkey, base):
    care = tkey == "carepackage"
    tier = "legendary" if care else tkey
    assert base != "cake" and base in FOOD_TINT_BASES
    count = food_count(tier, base, care)
    unstackable = base in FOOD_NONSTACK
    stack_count = 1 if unstackable or count == 1 else {"type": "minecraft:uniform", "min": 1, "max": count}
    rolls = (1, 2) if unstackable else 1
    entries = []
    ordinary = fresh_item(base, food_plain_rarity(care), "food", count=stack_count, weight=27)
    if base == "suspicious_stew":
        for effect in STEW_EFFECTS:
            entries.append(soup_clone(ordinary, effect))
    else:
        entries.append(ordinary)
    for state in FOOD_STATES:
        variant = stamp(read_stock("pubb:food/" + state + "_" + base), "iridescent", "food", RARE, CATS)
        setmods(variant, [m for m in mods(variant) if mtype(m) != "set_count"])
        set_component(variant, "minecraft:enchantment_glint_override", True)
        with_count(variant, stack_count)
        variant["weight"] = 1
        if base == "suspicious_stew":
            for effect in STEW_EFFECTS:
                entries.append(soup_clone(variant, effect))
        else:
            entries.append(variant)
    if tkey == "rare" and base == "dried_kelp":
        recipe = next(
            recipe for recipe in load(SRC / "recipes.json")["recipes"]
            if recipe.get("id") == "rare/food/dried_kelp/4_16_e882693d"
        )
        flame_kelp = stamp(recipe["original"], None, "food", RARE, CATS)
        with_count(flame_kelp, (1, 3))
        flame_kelp["weight"] = 1
        entries.append(flame_kelp)
    return rawwith(entries, rolls)


def build_food(tier, care=False):
    tkey = "carepackage" if care else tier
    weights = FOOD_WEIGHTS["legendary" if care else tier]
    total = sum(weights)
    entries = []
    for gi, bases in enumerate(FOOD_GROUPS.values()):
        if weights[gi] == 0:
            continue
        each = Fraction(weights[gi], total * len(bases))
        for base in bases:
            if base == "cake":
                entries.append(fresh_item("cake", food_plain_rarity(care), "food", count=1, weight=each))
            else:
                entries.append(as_ref("pubb:tint/food/" + tkey + "/" + base, weight=each))
    return make_offer(entries)


ARROW_COUNTS = {"rare": [4, 8, 16], "epic": [8, 16], "legendary": [8]}
TIPPED_ARROWS = {
    "rare": [("weakness", 4), ("leaping", 4), ("night_vision", 4), ("poison", 4), ("regeneration", 4),
             ("slowness", 4), ("harming", 8), ("slow_falling", 8), ("slowness", 8), ("swiftness", 8),
             ("invisibility", 8), ("strength", 8), ("turtle_master", 8), ("water_breathing", 8),
             ("weaving", 8), ("wind_charged", 8), ("infested", 8), ("oozing", 8)],
    "legendary": [("harming", 8), ("slow_falling", 8), ("slowness", 8), ("swiftness", 8),
                  ("invisibility", 8), ("strength", 8), ("turtle_master", 8), ("water_breathing", 8),
                  ("weaving", 8), ("wind_charged", 8), ("infested", 8), ("oozing", 8)],
}
TIPPED_ARROWS["epic"] = list(TIPPED_ARROWS["rare"])
FIREWORK_COMPONENT = {
    "minecraft:fireworks": {
        "flight_duration": 1,
        "explosions": [{
            "shape": "small_ball", "colors": [16777215], "fade_colors": [],
            "has_trail": False, "has_twinkle": False,
        }],
    }
}


def build_ammo(tier):
    arrows = [fresh_item("arrow", tier, "ammo", count=(1, n)) for n in ARROW_COUNTS[tier]]
    arrows.append(fresh_item("spectral_arrow", tier, "ammo", count=(1, 8)))
    for effect, count in TIPPED_ARROWS[tier]:
        arrows.append(fresh_item("tipped_arrow", tier, "ammo", count=(1, count),
                                 components={"minecraft:potion_contents": {"potion": "minecraft:" + effect}}))
    aw = Fraction(1, 3) / len(arrows)
    for e in arrows:
        e["weight"] = aw
    entries = list(arrows)
    e = fresh_item("firework_rocket", tier, "ammo", count=(1, 8), components=FIREWORK_COMPONENT)
    e["weight"] = Fraction(1, 3)
    entries.append(e)
    e = fresh_item("wind_charge", tier, "ammo", count=(1, 4))
    e["weight"] = Fraction(1, 3)
    entries.append(e)
    return make_offer(entries)


SPLASH_POTIONS = [
    "fire_resistance", "harming", "healing", "invisibility", "leaping", "long_fire_resistance",
    "long_invisibility", "long_night_vision", "long_poison", "long_regeneration", "long_slow_falling",
    "long_slowness", "long_strength", "long_turtle_master", "long_water_breathing", "night_vision",
    "oozing", "poison", "regeneration", "slow_falling", "slowness", "strength", "strong_harming",
    "strong_healing", "strong_poison", "strong_regeneration", "strong_slowness", "strong_strength",
    "strong_swiftness", "strong_turtle_master", "swiftness", "turtle_master", "water_breathing", "weakness",
]
LINGERING_POTIONS = ["harming", "infested", "oozing", "poison", "slowness", "weaving", "wind_charged"]
XP_POTION_COUNTS = {"rare": 8, "epic": 16, "legendary": 32}


def build_potion(tier):
    first = []
    for potion in SPLASH_POTIONS:
        first.append(fresh_item("splash_potion", tier, "potion", weight=1,
                                components={"minecraft:potion_contents": {"potion": "minecraft:" + potion}}))
    for potion in LINGERING_POTIONS:
        first.append(fresh_item("lingering_potion", tier, "potion", weight=1,
                                components={"minecraft:potion_contents": {"potion": "minecraft:" + potion}}))
    assert len(first) == 41
    second = [{"type": "minecraft:empty", "weight": 20},
              fresh_item("experience_bottle", tier, "potion", count=(1, XP_POTION_COUNTS[tier]), weight=80)]
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": normalize_entries(first)},
        {"rolls": 1, "entries": normalize_entries(second)},
    ]}


ARTIFACT_SHOWCASE = [
    "blink", "bounce", "bulwark", "c4", "crowbar", "gnome", "got_to_go", "k1ll_at_once", "kevlar",
    "kill_at_once", "not_today", "owl", "piercer", "protector", "reach", "shadowstep", "shell", "skyfall",
    "ssg_8000", "thorns", "titan", "waterstrider", "windcloak",
]
LEGACY_INTERFERE = ["corrupt", "disarm", "erode", "pollute", "qilin", "shuffle"]


def stamp_artifact_tree(entry):
    q = copy.deepcopy(entry)
    t = q.get("type")
    if t == "minecraft:item":
        return stamp(q, "artifact", "artifact", RARE, CATS)
    if t == "minecraft:loot_table":
        if q.get("value") == "pubb:artifact/showcase/ssg_8000_arrows":
            q["value"] = "pubb:artifact/showcase/ssg_8000_arrows_artifact"
        return q
    if "children" in q:
        q["children"] = [stamp_artifact_tree(c) for c in q["children"]]
        assert t in ("minecraft:group", "minecraft:alternatives"), (t, q.keys())
        return q
    raise AssertionError(("unexpected artifact node", t, sorted(q.keys())))


def artifact_bundle_children(name):
    if name == "c4":
        raw = load(LT / "artifact/c4.json")
        children = [stamp_artifact_tree(pool["entries"][0]) for pool in raw["pools"]]
    elif name == "ssg_8000":
        raw = load(LT / "artifact/showcase/ssg_8000.json")
        tree = stamp_artifact_tree(raw["pools"][0]["entries"][0])
        assert tree.get("type") == "minecraft:group" and len(tree.get("children", [])) == 2
        children = tree["children"]
    else:
        raise AssertionError(name)
    for q in children:
        q.pop("weight", None)
        q.pop("quality", None)
    return children


def artifact_bundle_tables():
    out = {}
    for name in ("c4", "ssg_8000"):
        children = artifact_bundle_children(name)
        assert len(children) == 2
        out["internal/bundle/" + name + "_artifact"] = {
            "type": "minecraft:generic",
            "pools": [{"rolls": 1, "entries": [copy.deepcopy(child)]} for child in children],
        }
    return out


def artifact_core_entries():
    entries = []
    for name in ARTIFACT_SHOWCASE:
        if name in ("c4", "ssg_8000"):
            e = as_ref("pubb:internal/bundle/" + name + "_artifact")
        else:
            raw = load(LT / "artifact/showcase" / (name + ".json"))
            assert len(raw["pools"]) == 1 and len(raw["pools"][0]["entries"]) == 1, name
            e = stamp_artifact_tree(raw["pools"][0]["entries"][0])
        e["weight"] = 1
        entries.append(e)
    assert len(entries) == 23
    e = stamp(read_stock("pubb:item/repeater_crossbow"), "artifact", "artifact", RARE, CATS)
    e["weight"] = 1
    entries.append(e)
    assert len(entries) == 24
    return entries


def lamp_entry():
    components = {
        "minecraft:item_name": {"text": "阿拉丁神灯 | Aladdin's Lamp", "color": "#FFD700", "bold": True, "italic": False},
        "minecraft:lore": [
            {"text": "右键饮用，消耗神灯并补全你所缺少的装备与补给。", "color": "#FFD700", "italic": False},
            {"text": "Right-click to drink; the lamp is consumed and grants the gear and supplies you lack.",
             "color": "dark_gray", "italic": True},
        ],
        "minecraft:custom_data": {"rims_lamp": True},
        "minecraft:max_stack_size": 1,
        "minecraft:consumable": {
            "consume_seconds": 0.05, "animation": "none", "has_consume_particles": False,
            "sound": "minecraft:block.beacon.activate",
        },
        "minecraft:use_cooldown": {"seconds": 1.0, "cooldown_group": "pubb:lamp"},
        "minecraft:enchantment_glint_override": True,
        # paper is not a BlockItem: right-click in the air AND on a block reach
        # Consumable.startConsuming -> consume_item.  The item model preserves
        # the original yellow shulker-box appearance without BlockItem.useOn.
        "minecraft:item_model": "minecraft:yellow_shulker_box",
    }
    return fresh_item("paper", "legacy", "tool", components=components)


def legacy_entries(include_lamp=True):
    entries = []
    ingots = load(LT / "artifact/ingot_sword.json")
    for raw in ingots["pools"][0]["entries"]:
        e = stamp(raw, "legacy", "weapon", RARE, CATS)
        e["weight"] = 1
        entries.append(e)
    for key in LEGACY_INTERFERE:
        e = stamp(read_stock("pubb:item/interfere_" + key), "legacy",
                  "tool" if key == "disarm" else "weapon", RARE, CATS)
        e["weight"] = 1
        entries.append(e)
    if include_lamp:
        e = lamp_entry()
        e["weight"] = 1
        entries.append(e)
    return entries


def build_legacy_pool(blank_weight=539):
    entries = legacy_entries()
    entries.append({"type": "minecraft:empty", "weight": blank_weight})
    return normalize_entries(entries)


def build_care_artifact():
    entries = artifact_core_entries() + legacy_entries(include_lamp=False)
    for e in entries:
        e["weight"] = 1
    assert len(entries) == 34
    return make_offer(entries)


def build_rockets_offer():
    entries = []
    for name in ROCKETS:
        e = stamp(read_stock("pubb:item/" + name), "legendary", "weapon", RARE, CATS)
        e["weight"] = 1
        entries.append(e)
    return make_offer(entries)


def category_count_patterns(tier):
    draws = CATEGORY_DRAWS[tier]
    weights = {
        cat: OUTER[tier][cat] * (1 if cat in ("weapon", "armor", "tool") else 2)
        for cat in ALL_CATEGORIES
    }
    if tier == "rare":
        weights["food"] *= Fraction(2, 5)
        weights["tactic"] *= Fraction(2, 5)
    patterns = []
    for counts in product(range(3), repeat=len(ALL_CATEGORIES)):
        if sum(counts) != draws:
            continue
        weight = Fraction(math.factorial(draws), 1)
        for count in counts:
            weight /= math.factorial(count)
        for cat, count in zip(ALL_CATEGORIES, counts):
            weight *= weights[cat] ** count
        patterns.append(("".join(str(count) for count in counts), counts, weight))
    return patterns


def category_count_table(tier, counts):
    pools = []
    for cat, count in zip(ALL_CATEGORIES, counts):
        if count == 0:
            continue
        route = "pubb:roll/" + tier + "/" + cat if tier in ("rare", "epic") \
            else "pubb:offer/" + tier + "/" + cat
        pools.append({"rolls": count, "entries": [as_ref(route, 1)]})
    return {"type": "minecraft:generic", "pools": pools}


def build_tier(tier):
    patterns = category_count_patterns(tier)
    entries = [as_ref("pubb:offer/" + tier + "/category_counts/" + pattern_id, weight)
               for pattern_id, _, weight in patterns]
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": [as_ref("pubb:offer/" + tier + "/metal", 1)]},
        {"rolls": 1, "entries": normalize_high_precision_entries(entries)},
    ]}


# Mirrored independent carepackage policy: five real category pools; non-material bulk tables emit two one-stack rolls (weapon: one rocket-capable plus one core-only), material uses the 8-roll pool.
CARE_BULK_ROLLS = (2, 2)
CARE_CATEGORY_SETS = list(combinations(ALL_CATEGORIES, 5))
CARE_CATEGORY_SET_DIR = "pubb:offer/carepackage/category_sets/"
CARE_BULK_DIR = "pubb:offer/carepackage/bulk/"
METAL_WEIGHTS = {
    "rare": {"copper_ingot": 30, "iron_ingot": 30, "gold_ingot": 20, "diamond": 10},
    "epic": {"copper_ingot": 18, "iron_ingot": 27, "gold_ingot": 27, "diamond": 18},
    "legendary": {"copper_ingot": 45, "iron_ingot": 90, "gold_ingot": 90, "diamond": 135},
}


def metal_count_max(tier, item):
    base_max = {"rare": 4, "epic": 6, "legendary": 8}[tier]
    return base_max if item == "diamond" else base_max * 2


def build_care_weapon():
    # Only the first of the two weapon slots may draw from the rocket family.
    # The second slot is core-only, keeping the weapon category at two stacks
    # while making more than one rocket per airdrop impossible.
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": normalize_entries([
            as_ref("pubb:offer/carepackage/rockets", 3),
            as_ref("pubb:offer/carepackage/weapon_core", 2),
        ])},
        {"rolls": 1, "entries": normalize_entries([
            as_ref("pubb:offer/carepackage/weapon_core", 1),
        ])},
    ]}


def build_care_supplies():
    # One uniform selector over all 126 real five-category tables.
    entries = [as_ref(CARE_CATEGORY_SET_DIR + "_".join(category_set), 1)
               for category_set in CARE_CATEGORY_SETS]
    assert len(entries) == 126
    return make_offer(entries)


def build_tier_carepackage():
    # Native rolls only: one artifact, one supply-set, and one metal result.
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": normalize_entries([as_ref("pubb:offer/carepackage/artifact", 1)])},
        {"rolls": 1, "entries": normalize_entries([as_ref("pubb:offer/carepackage/supplies", 1)])},
        {"rolls": 1, "entries": normalize_entries([as_ref("pubb:offer/carepackage/metal", 1)])},
    ]}


def build_metal_offer(tier):
    return make_offer([fresh_item(name, tier, "material",
                                  count={"type": "minecraft:uniform", "min": 1, "max": metal_count_max(tier, name)},
                                  weight=weight)
                       for name, weight in METAL_WEIGHTS[tier].items()])


def care_category_set_path(category_set):
    return "pubb/loot_table/offer/carepackage/category_sets/" + "_".join(category_set) + ".json"


def build_care_category_set(category_set):
    assert len(category_set) == 5 and len(set(category_set)) == 5 and all(c in ALL_CATEGORIES for c in category_set)
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": [as_ref(CARE_BULK_DIR + cat, 1)]} for cat in category_set
    ]}


def build_care_bulk(cat):
    if cat == "weapon":
        return build_care_weapon()
    elif cat == "armor":
        entries = copy.deepcopy(build_armor("legendary")["pools"][0]["entries"])
    elif cat == "tool":
        entries = copy.deepcopy(build_tool("legendary")["pools"][0]["entries"])
    elif cat == "tactic":
        entries = copy.deepcopy(build_tactic("legendary")["pools"][0]["entries"])
    elif cat == "block":
        entries = copy.deepcopy(build_block("legendary", care=True)["pools"][0]["entries"])
    elif cat == "ammo":
        entries = copy.deepcopy(build_ammo("legendary")["pools"][0]["entries"])
    elif cat == "material":
        return build_material("legendary", care=True)
    elif cat == "food":
        outer = build_food("legendary", care=True)["pools"][0]["entries"]
        entries = []
        for parent in outer:
            if parent["type"] == "minecraft:item":
                entries.append(copy.deepcopy(parent))
                continue
            assert parent["type"] == "minecraft:loot_table"
            base = parent["value"].rsplit("/", 1)[-1]
            inner_pool = build_tint_food("carepackage", base)["pools"][0]
            for leaf in inner_pool["entries"]:
                q = copy.deepcopy(leaf)
                q["weight"] = Fraction(q.get("weight", 1)) * Fraction(parent["weight"], 1)
                entries.append(q)
        # Stews are generated as count-2 unstackable stacks; keep them in the
        # ordinary food offers, but do not let one bulk roll occupy two slots.
        entries = [e for e in normalize_entries(entries)
                   if e["name"].rsplit(":", 1)[-1] not in FOOD_NONSTACK]
    elif cat == "potion":
        raw = build_potion("legendary")
        entries = [copy.deepcopy(e) for e in raw["pools"][0]["entries"]]
        pweight = sum(Fraction(e.get("weight", 1)) for e in entries)
        for e in entries:
            e["weight"] = Fraction(e.get("weight", 1)) * 5
        xp = copy.deepcopy(raw["pools"][1]["entries"][1])
        xp["weight"] = pweight * 4
        entries.append(xp)
        entries = normalize_entries(entries)
    else:
        raise AssertionError(cat)
    return rawwith(entries, CARE_BULK_ROLLS)



def build_roll(start, cat):
    if start == "rare":
        entries = [as_ref("pubb:offer/rare/" + cat, 90), as_ref("pubb:offer/epic/" + cat, 9),
                   as_ref("pubb:offer/legendary/" + cat, 1)]
    elif start == "epic":
        entries = [as_ref("pubb:offer/epic/" + cat, 90), as_ref("pubb:offer/legendary/" + cat, 10)]
    else:
        raise AssertionError(start)
    return make_offer(entries)


def build_draw(tier):
    if tier in TIERS:
        pools = [
            {"rolls": 1, "entries": [as_ref("pubb:tier/" + tier, 1)]},
            {"rolls": 1, "entries": build_legacy_pool()},
        ]
    elif tier == "carepackage":
        return {"type": "minecraft:generic", "pools": [
            {"rolls": 1, "entries": [as_ref("pubb:tier/carepackage", 1)]}
        ]}
    else:
        raise AssertionError(tier)
    return {"type": "minecraft:generic", "pools": pools}


def build_alias(target):
    return make_offer([as_ref(target, 1)])


def expand_integer_uniform_counts(entries):
    expanded = []
    for entry in entries:
        variants = [copy.deepcopy(entry)]
        for index, modifier in enumerate(mods(entry)):
            count = modifier.get("count") if mtype(modifier) == "set_count" else None
            if not (isinstance(count, dict)
                    and count.get("type") == "minecraft:uniform"
                    and isinstance(count.get("min"), int)
                    and isinstance(count.get("max"), int)):
                continue
            low, high = count["min"], count["max"]
            if low < 0 or high < low:
                raise ValueError("invalid integer uniform count: " + repr(count))
            choices = range(low, high + 1)
            choices_count = high - low + 1
            next_variants = []
            for variant in variants:
                weight = Fraction(variant.get("weight", 1)) / choices_count
                for value in choices:
                    choice = copy.deepcopy(variant)
                    modifiers = mods(choice)
                    modifiers[index]["count"] = value
                    setmods(choice, modifiers)
                    choice["weight"] = weight
                    next_variants.append(choice)
            variants = next_variants
        expanded.extend(variants)
    return normalize_high_precision_entries(expanded)


def expand_nested_integer_counts(entry, data_rel, path, helpers):
    if not isinstance(entry, dict):
        return entry
    result = copy.deepcopy(entry)
    children = result.get("children")
    if isinstance(children, list):
        expanded_children = []
        for index, child in enumerate(children):
            child_path = path + ".children." + str(index)
            child = expand_nested_integer_counts(child, data_rel, child_path, helpers)
            if isinstance(child, dict) and any(
                mtype(modifier) == "set_count"
                and isinstance(modifier.get("count"), dict)
                and modifier["count"].get("type") == "minecraft:uniform"
                and isinstance(modifier["count"].get("min"), int)
                and isinstance(modifier["count"].get("max"), int)
                for modifier in mods(child)
            ):
                wrapper = {"type": "minecraft:loot_table"}
                helper_source = copy.deepcopy(child)
                for field in ("weight", "quality", "conditions"):
                    if field in helper_source:
                        wrapper[field] = helper_source.pop(field)
                digest = hashlib.sha256((data_rel + "#nested#" + child_path).encode("utf-8")).hexdigest()[:16]
                helper_id = "pubb:internal/count/" + digest
                helpers["internal/count/" + digest] = {
                    "type": "minecraft:generic",
                    "pools": [{"rolls": 1, "entries": expand_integer_uniform_counts([helper_source])}],
                }
                wrapper["value"] = helper_id
                child = wrapper
            expanded_children.append(child)
        result["children"] = expanded_children
    return result


def expand_integer_uniforms(expected):
    expanded = {}
    for key, original in expected.items():
        obj = copy.deepcopy(original)
        if not isinstance(obj, dict) or not isinstance(obj.get("pools"), list):
            expanded[key] = obj
            continue
        data_rel = expected_path(key).relative_to(DATA).as_posix()
        nested_helpers = {}
        preserve_native_counts = (
            data_rel.startswith("pubb/loot_table/tint/food/")
            or data_rel.startswith("pubb/loot_table/offer/block/")
            or data_rel == "pubb/loot_table/offer/carepackage/bulk/block.json"
        )
        for pool_index, pool in enumerate(obj["pools"]):
            entries = [
                expand_nested_integer_counts(entry, data_rel,
                    "pool." + str(pool_index) + ".entry." + str(entry_index), nested_helpers)
                for entry_index, entry in enumerate(pool.get("entries", []))
            ]
            pool["entries"] = entries if preserve_native_counts else expand_integer_uniform_counts(entries)
            rolls = pool.get("rolls")
            if not (isinstance(rolls, dict)
                    and rolls.get("type") == "minecraft:uniform"
                    and isinstance(rolls.get("min"), int)
                    and isinstance(rolls.get("max"), int)):
                continue
            low, high = rolls["min"], rolls["max"]
            if low < 1 or high < low:
                raise ValueError("invalid integer uniform rolls: " + repr(rolls))
            if low == high:
                pool["rolls"] = low
                continue
            if set(pool) - {"rolls", "entries"}:
                raise ValueError("unsupported pool fields for integer-uniform rolls: " + key)
            digest = hashlib.sha256((data_rel + "#" + str(pool_index)).encode("utf-8")).hexdigest()[:16]
            helper = "internal/rolls/" + digest
            expanded[helper] = {
                "type": "minecraft:generic",
                "pools": [{"rolls": 1, "entries": copy.deepcopy(pool["entries"])}],
            }
            pool["rolls"] = 1
            pool["entries"] = normalize_entries([
                {
                    "type": "minecraft:group",
                    "weight": 1,
                    "children": [as_ref("pubb:" + helper) for _ in range(count)],
                }
                for count in range(low, high + 1)
            ])
        expanded.update(nested_helpers)
        expanded[key] = obj
    return expanded


def build_design_expected():
    out = {}
    out.update(build_enchant_modifiers())
    for group in BLOCK_GROUP_ORDER:
        out["offer/block/" + group] = build_block_group(group)
    for tier in TIERS:
        out["offer/" + tier + "/metal"] = build_metal_offer(tier)
        out["offer/" + tier + "/weapon"] = add_empty_probability(build_weapon(tier))
        out["offer/" + tier + "/armor"] = add_empty_probability(build_armor(tier))
        out["offer/" + tier + "/tool"] = add_empty_probability(build_tool(tier))
        out["offer/" + tier + "/tactic"] = add_empty_probability(build_tactic(tier))
        out["offer/" + tier + "/material"] = build_material(tier)
        out["offer/" + tier + "/block"] = add_empty_probability(build_block(tier))
        out["offer/" + tier + "/food"] = add_empty_probability(build_food(tier))
        out["offer/" + tier + "/ammo"] = add_empty_probability(build_ammo(tier))
        out["offer/" + tier + "/potion"] = add_empty_probability(build_potion(tier))
    out["offer/carepackage/weapon_core"] = build_weapon("legendary", care=True)
    out["offer/carepackage/metal"] = build_metal_offer("legendary")
    out["offer/carepackage/artifact"] = build_care_artifact()
    out["offer/carepackage/rockets"] = build_rockets_offer()
    out["offer/carepackage/supplies"] = build_care_supplies()
    for cat in ALL_CATEGORIES:
        out["offer/carepackage/bulk/" + cat] = build_care_bulk(cat)
    for category_set in CARE_CATEGORY_SETS:
        out["offer/carepackage/category_sets/" + "_".join(category_set)] = build_care_category_set(category_set)
    for tkey in list(TIERS) + ["carepackage"]:
        for base in FOOD_TINT_BASES:
            out["tint/food/" + tkey + "/" + base] = build_tint_food(tkey, base)
    for tier in TIERS:
        for pattern_id, counts, _ in category_count_patterns(tier):
            out["offer/" + tier + "/category_counts/" + pattern_id] = \
                category_count_table(tier, counts)
        out["tier/" + tier] = build_tier(tier)
    out["tier/carepackage"] = build_tier_carepackage()
    for start in ("rare", "epic"):
        for cat in ALL_CATEGORIES:
            out["roll/" + start + "/" + cat] = build_roll(start, cat)
    for tier in list(TIERS) + ["carepackage"]:
        out["draw/" + tier] = build_draw(tier)
    for old, target in zip(("poor", "medium", "rich", "care_package"),
                           ("pubb:draw/rare", "pubb:draw/epic", "pubb:draw/legendary", "pubb:draw/carepackage")):
        out["pubb/" + old] = build_alias(target)
    for old, target in zip(("poor", "medium", "rich"),
                           ("pubb:draw/rare", "pubb:draw/epic", "pubb:draw/legendary")):
        out["opencase/" + old] = build_alias(target)
    out.update(artifact_bundle_tables())
    out["compat/artifact"] = make_offer(artifact_core_entries())
    lamp = lamp_entry()
    lamp["weight"] = 1
    out["compat/lamp"] = make_offer([lamp])
    for obj in out.values():
        strip_forbidden_enchantments(obj)
    return out


def build_expected():
    return expand_integer_uniforms(build_design_expected())


# ===========================================================================
# Semantic checks (operate on the ACTUAL generated JSON, not on builder code)
# ===========================================================================
def expected_path(key):
    if key == "compat/artifact":
        return LT / "artifact.json"
    if key == "compat/lamp":
        return LT / "artifact/lamp.json"
    if key == "opencase/poor":
        return DATA / "opencase/loot_table/poor.json"
    if key == "opencase/medium":
        return DATA / "opencase/loot_table/medium.json"
    if key == "opencase/rich":
        return DATA / "opencase/loot_table/rich.json"
    if key.startswith("item_modifier/"):
        return DATA / "pubb/item_modifier" / (key.split("/", 1)[1] + ".json")
    if key.startswith("pubb/"):
        return LT / (key.split("/", 1)[1] + ".json")
    return LT / (key + ".json")


def actual_owned_paths():
    out = []
    for d in OWNED_GENERATED_DIRS:
        out.extend(p for p in (LT / d).rglob("*.json") if p.is_file())
    out.extend(p for p in (DATA / OWNED_ITEM_MODIFIER_DIR).rglob("*.json") if p.is_file())
    for old in ("poor", "medium", "rich", "care_package"):
        out.append(LT / (old + ".json"))
    for old in ("poor", "medium", "rich"):
        out.append(DATA / "opencase/loot_table" / (old + ".json"))
    out.extend(DATA / x for x in COMPAT_REL)
    return {p.resolve() for p in out if p.is_file()}


def first_diff(a, b, at="$"):
    if type(a) is not type(b):
        return (at + ": expected type " + type(a).__name__ + ", actual " + type(b).__name__)
    if isinstance(a, dict):
        for k in sorted(set(a) | set(b)):
            if k not in a:
                return at + "." + str(k) + ": unexpected actual key"
            if k not in b:
                return at + "." + str(k) + ": missing actual key"
            d = first_diff(a[k], b[k], at + "." + str(k))
            if d:
                return d
        return None
    if isinstance(a, list):
        if len(a) != len(b):
            return at + ": expected list length " + str(len(a)) + ", actual " + str(len(b))
        for i, (x, y) in enumerate(zip(a, b)):
            d = first_diff(x, y, at + "[" + str(i) + "]")
            if d:
                return d
        return None
    if a != b:
        return at + ": expected " + repr(a)[:140] + ", actual " + repr(b)[:140]
    return None


def check_metadata():
    global RARE_LABEL, CAT_LABEL
    RARE_LABEL = {k: v.get("english", "") + " | " + v.get("chinese", "") for k, v in RARE.items()}
    CAT_LABEL = {k: v.get("label", v.get("english", "") + " | " + v.get("chinese", "")) for k, v in CATS.items()}
    if CATS.get("infinite", {}).get("label") != "Infinite | 无限":
        fail("category infinite label must be Infinite | 无限")
    if sorted(CATS) != sorted(CAT_REQUIRED):
        fail("loot_source categories keys: expected " + repr(list(CAT_REQUIRED)) + ", got " + repr(list(CATS)))
    if sorted(RARE) != sorted(RARE_REQUIRED):
        fail("loot_source rarity keys: expected " + repr(list(RARE_REQUIRED)) + ", got " + repr(list(RARE)))
    inf = CATS.get("infinite", {})
    if inf.get("english") != "Infinite":
        fail("category infinite english must be 'Infinite', got " + repr(inf.get("english")))
    if inf.get("chinese") != "无限":
        fail("category infinite chinese must be '无限', got " + repr(inf.get("chinese")))
    iri = RARE.get("iridescent", {})
    if iri.get("english") != "IRIDESCENT":
        fail("rarity iridescent english must be 'IRIDESCENT', got " + repr(iri.get("english")))
    if iri.get("chinese") != "异色":
        fail("rarity iridescent chinese must be '异色', got " + repr(iri.get("chinese")))
    wanted_rarity = {
        "rare": ("RARE", "稀有", "#55FFFF"), "epic": ("EPIC", "史诗", "#C86BFF"),
        "legendary": ("LEGENDARY", "传说", "#FFAA00"), "artifact": ("ARTIFACT", "神器", "#FF5555"),
        "legacy": ("LEGACY", "遗物", "#00E5C7"), "iridescent": ("IRIDESCENT", "异色", "#ED4B86"),
    }
    for k, (en, zh, color) in wanted_rarity.items():
        got = (RARE.get(k, {}).get("english"), RARE.get(k, {}).get("chinese"), RARE.get(k, {}).get("color"))
        if got != (en, zh, color):
            fail("locked rarity label/colour changed for " + k + ": expected " + repr((en, zh, color)) + ", got " + repr(got))
    if len({RARE[k].get("english") for k in RARE}) != len(RARE):
        fail("rarity english labels are not unique")
    if len({CATS[k].get("english") for k in CATS}) != len(CATS):
        fail("category english labels are not unique")
    # These are the two renamed/new visual labels that caused the redesign.
    if not all(RARE.get(k, {}).get("color") for k in RARE_REQUIRED):
        fail("one or more locked rarities lack a colour")


def check_owned_and_snapshot(expected, docs):
    exp_paths = {expected_path(k).resolve(): k for k in expected}
    actual = actual_owned_paths()
    missing_files = exp_paths.keys() - actual
    extra_files = actual - exp_paths.keys()
    for p in sorted(missing_files):
        fail("missing generated file: " + str(p.relative_to(ROOT)))
    for p in sorted(extra_files):
        fail("unexpected generated JSON file: " + str(p.relative_to(ROOT)))
    if EXPECTED_GENERATED_COUNT is not None and len(exp_paths) != EXPECTED_GENERATED_COUNT:
        fail("checker expected-key count is " + str(len(exp_paths)) + ", lock says " + str(EXPECTED_GENERATED_COUNT))
    if EXPECTED_GENERATED_COUNT is not None and len(actual) != EXPECTED_GENERATED_COUNT:
        fail("owned generated file count is " + str(len(actual)) + ", expected " + str(EXPECTED_GENERATED_COUNT))
    counts = {"offer": 0, "tint": 0, "tier": 0, "roll": 0, "draw": 0,
              "alias": 0, "compat": 0, "internal": 0, "item_modifier": 0}
    for k in expected:
        if k.startswith("offer/"):
            counts["offer"] += 1
        elif k.startswith("tint/"):
            counts["tint"] += 1
        elif k.startswith("tier/"):
            counts["tier"] += 1
        elif k.startswith("roll/"):
            counts["roll"] += 1
        elif k.startswith("draw/"):
            counts["draw"] += 1
        elif k.startswith("compat/"):
            counts["compat"] += 1
        elif k.startswith("internal/"):
            counts["internal"] += 1
        elif k.startswith("item_modifier/"):
            counts["item_modifier"] += 1
        else:
            counts["alias"] += 1
    STATS["owned"] = counts
    pattern_count = sum(len(category_count_patterns(tier)) for tier in TIERS)
    want = {"offer": 174 + pattern_count, "tint": 116, "tier": 4, "roll": 18, "draw": 4,
            "alias": 7, "compat": 2, "internal": 18, "item_modifier": 76}
    for k, n in want.items():
        if counts[k] != n:
            fail("generated " + k + " count is " + str(counts[k]) + ", expected " + str(n))
    mismatches = 0
    for key, obj in expected.items():
        p = expected_path(key)
        if not p.is_file():
            continue
        try:
            actual_obj = load(p)
        except Exception as exc:
            fail("invalid JSON " + str(p.relative_to(ROOT)) + ": " + str(exc))
            continue
        if not key.startswith("item_modifier/"):
            docs[key] = actual_obj
        if actual_obj != obj:
            mismatches += 1
            if mismatches <= 12:
                d = first_diff(obj, actual_obj)
                # The independently rebuilt object does not have the always-on weights
                # re-normalised until make_offer; both sides are serialized dictionaries.
                fail("generated table differs from independent rebuild: " + key + " -> " + str(d))
    if mismatches:
        fail(str(mismatches) + " generated files differ from the independent expected rebuild (first 12 shown)")
    STATS["byte_identical_not_required"] = True
    # Old output/retired files must be absent (directories as well as JSON files).
    for rel in STALE_PATHS:
        p = DATA / rel
        if p.exists():
            fail("retired loot output still exists: " + rel)
    for rel in ("pubb/loot_table/not_today.json", "pubb/loot_table/gift_tree", "pubb/loot_table/old"):
        if (DATA / rel).exists():
            fail("retired loot output still exists: " + rel)
    # Stale gift generated output is explicitly forbidden everywhere under data/opencase.
    ogift = DATA / "opencase/loot_table/gift"
    if ogift.exists():
        fail("retired gift loot tree still exists: opencase/loot_table/gift")


def walk_refs(node):
    if isinstance(node, dict):
        if node.get("type") == "minecraft:loot_table" and isinstance(node.get("value"), str):
            yield node["value"]
        for v in node.values():
            yield from walk_refs(v)
    elif isinstance(node, list):
        for v in node:
            yield from walk_refs(v)


def iter_reachable_items(docs, key, seen=None):
    """Yield (location, item leaf) through every reachable loot-table ref."""
    if seen is None:
        seen = set()
    if key in seen:
        return
    seen.add(key)
    obj = docs.get(key)
    if not isinstance(obj, dict):
        return
    yield from iter_items(obj, key)
    for rid in walk_refs(obj):
        if not rid.startswith("pubb:"):
            continue
        target = rid.split(":", 1)[1]
        if target.startswith("loot_table/"):
            target = target[len("loot_table/"):]
        yield from iter_reachable_items(docs, target, seen)


def check_reference_graph(docs):
    graph = {}
    total_refs = 0
    for key, obj in docs.items():
        ids = list(walk_refs(obj))
        total_refs += len(ids)
        graph[key] = set()
        for rid in ids:
            if not rid.startswith("pubb:"):
                fail(key + ": unexpected loot-table namespace in reference " + repr(rid))
                continue
            target = rid.split(":", 1)[1]
            if target.startswith("loot_table/"):
                target = target[len("loot_table/"):]
            if target not in docs:
                fail(key + ": dangling/incomplete loot-table reference " + rid)
                continue
            graph[key].add(target)
    STATS["loot_table_refs"] = total_refs
    # cycle detection (all reachable and unreachable owned tables).
    color = {}

    def visit(k):
        color[k] = 1
        for n in graph.get(k, ()):
            if color.get(n) == 1:
                fail("cycle in loot-table references at " + k + " -> " + n)
            elif not color.get(n):
                visit(n)
        color[k] = 2

    for k in graph:
        if not color.get(k):
            visit(k)
    # reachability from the four public draw entry points.
    seen = set()
    stack = ["draw/rare", "draw/epic", "draw/legendary", "draw/carepackage"]
    while stack:
        k = stack.pop()
        if k in seen or k not in graph:
            continue
        seen.add(k)
        stack.extend(graph[k])
    STATS["reachable_from_draw"] = len(seen)
    STATS["generated_but_not_reachable_from_draw"] = sorted(set(graph) - seen)
    # The 18 roll files and care rocket/artifact helpers must be reachable.
    must = ["offer/carepackage/artifact", "offer/carepackage/rockets",
            "tier/carepackage", "draw/carepackage", "compat/artifact", "compat/lamp"]
    must += ["roll/" + s + "/" + c for s in ("rare", "epic") for c in ALL_CATEGORIES]
    for k in must:
        if k not in docs:
            fail("required generated node absent: " + k)
        elif graph.get(k) is None:
            fail("required generated node could not be scanned: " + k)


def comps_of(entry):
    out = {}
    for m in mods(entry):
        if mtype(m) == "set_components":
            out.update(m.get("components", {}))
    return out


def count_of(entry):
    c = 1
    for m in mods(entry):
        if mtype(m) == "set_count":
            c = m.get("count", 1)
    return c


def max_count(entry):
    c = count_of(entry)
    if isinstance(c, int):
        return c
    if isinstance(c, dict) and c.get("type") == "minecraft:uniform":
        return int(c["max"])
    if isinstance(c, dict) and "value" in c:
        return int(c["value"])
    raise AssertionError("unrecognised count spec " + repr(c))


def count_equal(entry, expected):
    c = count_of(entry)
    return c == expected


def lore_of(entry):
    c = comps_of(entry)
    for k, v in c.items():
        if short(k) == "lore":
            return v
    return []


def iter_items(node, where):
    if isinstance(node, dict):
        if node.get("type") == "minecraft:item":
            yield where, node
        if "children" in node:
            for i, ch in enumerate(node.get("children", [])):
                yield from iter_items(ch, where + ".children[" + str(i) + "]")
        if "entries" in node and isinstance(node["entries"], list):
            for i, ch in enumerate(node["entries"]):
                yield from iter_items(ch, where + ".entries[" + str(i) + "]")
        if "pools" in node and isinstance(node["pools"], list):
            for i, ch in enumerate(node["pools"]):
                yield from iter_items(ch, where + ".pools[" + str(i) + "]")
        if "rolls" in node:
            pass
    elif isinstance(node, list):
        for i, ch in enumerate(node):
            yield from iter_items(ch, where + "[" + str(i) + "]")


def check_labels_and_stamps(docs):
    rlabels = {r.get("english", "") + " | " + r.get("chinese", ""): (k, r) for k, r in RARE.items()}
    clabels = {c.get("label", c.get("english", "") + " | " + c.get("chinese", "")): (k, c) for k, c in CATS.items()}
    leaves = 0
    for key, obj in docs.items():
        for where, e in iter_items(obj, key):
            leaves += 1
            comps = comps_of(e)
            lore = lore_of(e)
            if not isinstance(lore, list) or not lore:
                fail(where + ": item leaf has no stamped lore")
                continue
            last = lore[-1]
            if not isinstance(last, dict) or last.get("text") not in clabels:
                fail(where + ": final lore line is not a locked category label: " + repr(last))
                continue
            ck, cv = clabels[last.get("text")]
            if last.get("color") != cv.get("color", "#AAAAAA") or last.get("bold") is not False or last.get("italic") is not False:
                fail(where + ": category label style mismatch for " + ck)
            # Exactly one category label line is appended; it must be the final line.
            if sum(1 for line in lore if isinstance(line, dict) and line.get("text") in clabels) != 1:
                fail(where + ": repeated/missing category stamp")
            prev = lore[-2] if len(lore) > 1 else None
            if isinstance(prev, dict) and prev.get("text") in rlabels:
                rk, rv = rlabels[prev.get("text")]
                if prev.get("color") != rv.get("color") or prev.get("bold") is not True or prev.get("italic") is not False:
                    fail(where + ": rarity label style mismatch for " + rk)
                if sum(1 for line in lore if isinstance(line, dict) and line.get("text") in rlabels) != 1:
                    fail(where + ": repeated rarity stamp in " + key)
            # For an item with name override, the stamped lore must still end correctly.
            if "minecraft:item_name" in comps:
                # custom display names are only expected for lamp (asserted separately)
                pass
    STATS["item_leaves"] = leaves


def locked_enchant_class(name):
    if name in RT_ENCHANT_CLASSES:
        return name
    if name.endswith("_spear"):
        return "melee_spear"
    return next((candidate for suffix, candidate in (
        ("_sword", "sword"), ("_helmet", "helmet"),
        ("_chestplate", "chestplate"), ("_leggings", "leggings"),
        ("_boots", "boots"), ("_axe", "axe"),
        ("_pickaxe", "pickaxe"), ("_shovel", "shovel"),
        ("_hoe", "hoe"),
    ) if name.endswith(suffix)), None)


def check_durability_rules(docs):
    checked = 0
    enchanted_families = defaultdict(list)
    expected_damage = {
        "type": "minecraft:uniform", "min": 0.05, "max": 0.95,
    }
    for key, obj in docs.items():
        serialized = json.dumps(obj, ensure_ascii=False)
        for forbidden in FORBIDDEN_ENCHANTMENTS:
            if forbidden in serialized:
                fail(key + ": forbidden enchantment remains: " + forbidden)
        if not key.startswith("offer/") or key == "offer/carepackage/artifact":
            continue
        for where, entry in iter_items(obj, key):
            if not is_durable_item(entry):
                continue
            checked += 1
            modifiers = mods(entry)
            damage = [m.get("damage") for m in modifiers if mtype(m) == "set_damage"]
            if damage != [expected_damage]:
                fail(where + ": durable drop must receive one uniform 5%-95% damage modifier")
            mending = [
                m for m in modifiers
                if mtype(m) == "set_enchantments"
                and m.get("add") is True
                and m.get("enchantments") == {"minecraft:mending": 1}
            ]
            if len(mending) != 1:
                fail(where + ": durable drop must receive exactly one fixed Mending I modifier")
            if ENCHANT_MARKER in json.dumps(modifiers, ensure_ascii=False):
                fail(where + ": durable entry directly references the temporary enchantment marker")
            category = key.rsplit("/", 1)[-1]
            if category not in ("weapon", "weapon_core", "armor", "tool"):
                continue
            name = item_base_name(entry)
            cls = locked_enchant_class(name)
            if cls is None:
                fail(where + ": enchanted weapon/armor/tool has no locked candidate class")
                continue
            if any(mtype(m) == "enchant_randomly" for m in modifiers):
                fail(where + ": direct enchant_randomly is retired; use the shared sampler modifier")
            sampler_refs = []
            for modifier in modifiers:
                if not isinstance(modifier, dict) or mtype(modifier) != "sequence":
                    continue
                functions = modifier.get("functions")
                if not isinstance(functions, list):
                    fail(where + ": sequence modifier has no functions list")
                    continue
                for function in functions:
                    if isinstance(function, str) and function.startswith("pubb:enchant/"):
                        if modifier != {"type": "minecraft:sequence", "functions": [function]}:
                            fail(where + ": shared enchantment sampler must be the only function in its sequence wrapper")
                        sampler_refs.append(function)
                    elif not isinstance(function, dict) and not isinstance(function, str):
                        fail(where + ": invalid function in sequence modifier")
            if len(sampler_refs) != 1:
                fail(where + ": durable entry must reference exactly one shared enchantment sampler, got " + str(len(sampler_refs)))
                continue
            ref = sampler_refs[0]
            prefix = "pubb:enchant/" + cls + "/"
            if not ref.startswith(prefix):
                fail(where + ": enchantment sampler " + ref + " does not match locked class " + cls)
                continue
            tail = ref[len(prefix):]
            max_effective = min(len(ENCHANT_COUNT_WEIGHTS), len(enchant_slots(cls)))
            if not tail.isdigit() or not 1 <= int(tail) <= max_effective:
                fail(where + ": enchantment sampler " + ref + " has an invalid effective count for " + cls)
                continue
            enchanted_families[(key, name)].append((Fraction(entry.get("weight", 1)), int(tail)))
    STATS["durable_offer_entries"] = checked
    wanted = {count: Fraction(weight, sum(ENCHANT_COUNT_WEIGHTS))
              for count, weight in enumerate(ENCHANT_COUNT_WEIGHTS, start=1)}
    tolerance = Fraction(3, WEIGHT_QUANTIZE_TOTAL)
    for (key, name), variants in enchanted_families.items():
        if len(variants) != len(ENCHANT_COUNT_WEIGHTS):
            fail(key + "/" + name + ": enchantment count variants must cover requested 1..5 exactly")
            continue
        total = sum((weight for weight, _ in variants), Fraction(0))
        if total <= 0:
            fail(key + "/" + name + ": non-positive enchantment variant weight")
            continue
        assigned = defaultdict(list)
        cls = locked_enchant_class(name)
        for weight, effective in variants:
            share = weight / total
            matches = [count for count in wanted
                       if abs(share - wanted[count]) <= tolerance]
            if len(matches) != 1:
                fail(key + "/" + name + ": enchantment variant weight share "
                     + str(share) + " does not identify one requested count in 5:4:3:2:1")
                continue
            count = matches[0]
            assigned[count].append(effective)
            expected_effective = enchant_count(cls, count)
            if effective != expected_effective:
                fail(key + "/" + name + ": requested count " + str(count)
                     + " must use effective sampler " + str(expected_effective)
                     + ", got " + str(effective))
        if sorted(assigned) != list(range(1, len(ENCHANT_COUNT_WEIGHTS) + 1)) or any(len(v) != 1 for v in assigned.values()):
            fail(key + "/" + name + ": enchantment variants do not map one-to-one onto 5:4:3:2:1")
    STATS["durable_offer_entries"] = checked
    STATS["native_enchanted_item_families"] = len(enchanted_families)


def check_enchantment_modifiers():
    """Independently verify the native reservoir modifiers and their final outcomes."""
    checked = 0
    checked_keys = set()
    slot_counts = {}
    trident_trio = set(ENCHANT_MUTUALLY_EXCLUSIVE["trident"])
    for cls in RT_ENCHANT_CLASSES:
        slots = enchant_slots(cls)
        slot_counts[cls] = len(slots)
        options = ["minecraft:" + name for slot in slots for name in slot]
        if len(options) != len(set(options)):
            fail("enchantment sampler: duplicate enchantment across slots for " + cls)
        if any(option in ("minecraft:" + ENCHANT_MARKER, "minecraft:mending") for option in options):
            fail("enchantment sampler: marker or fixed Mending leaked into candidate slots for " + cls)
        if cls == "trident" and {name for slot in slots for name in slot if name in trident_trio} != trident_trio:
            fail("enchantment sampler: trident exclusive trio is not contained in one slot")
        for requested in range(1, len(ENCHANT_COUNT_WEIGHTS) + 1):
            k = enchant_count(cls, requested)
            key = "item_modifier/enchant/" + cls + "/" + str(k)
            checked_keys.add(key)
            path = expected_path(key)
            try:
                obj = load(path)
            except Exception as exc:
                fail(key + ": cannot load generated shared enchantment modifier: " + str(exc))
                continue
            if obj != enchant_sampler(cls, k):
                fail(key + ": shared enchantment modifier differs from the independent reservoir rebuild")
            functions = obj.get("functions") if isinstance(obj, dict) else None
            if obj.get("type") != "minecraft:sequence" or not isinstance(functions, list) or len(functions) < 2:
                fail(key + ": shared enchantment modifier must be a sequence with init/branches/clear")
                continue
            if functions[0] != enchant_init_marker():
                fail(key + ": shared enchantment modifier must initialize the marker to explicit state one")
            if functions[-1] != enchant_clear_marker():
                fail(key + ": shared enchantment modifier must clear the temporary marker")
            n = len(slots)
            remaining_branches = functions[1:-1]
            cursor = 0
            states = {(): Fraction(1)}
            for index, slot in enumerate(slots):
                remaining = n - index
                low = max(0, k - remaining)
                high = min(k - 1, index)
                slot_states = states
                next_states = defaultdict(Fraction)
                for selected in range(low, high + 1):
                    if cursor >= len(remaining_branches):
                        fail(key + ": shared enchantment modifier is missing a reservoir branch")
                        break
                    branch = remaining_branches[cursor]
                    cursor += 1
                    if branch.get("type") != "minecraft:filtered":
                        fail(key + ": reservoir branch must be a filtered modifier")
                        continue
                    filters = branch.get("item_filter", {}).get("predicates", {}).get("minecraft:enchantments", [])
                    if (len(filters) != 1
                            or filters[0].get("enchantments") != ENCHANT_MARKER
                            or filters[0].get("levels") != {"min": selected + 1, "max": selected + 1}):
                        fail(key + ": reservoir branch filter does not test marker state " + str(selected + 1))
                    on_pass = branch.get("on_pass", {})
                    conditions = on_pass.get("conditions", [])
                    chance = Fraction(k - selected, remaining)
                    if (on_pass.get("type") != "minecraft:sequence"
                            or len(conditions) != 1
                            or conditions[0].get("condition") != "minecraft:random_chance"
                            or conditions[0].get("chance") != float(chance)):
                        fail(key + ": reservoir branch chance must be (k-c)/(n-i) for slot "
                             + str(index) + " state " + str(selected))
                    pass_functions = on_pass.get("functions", [])
                    expected_options = ["minecraft:" + name for name in slot]
                    if (len(pass_functions) != 2
                            or pass_functions[0] != {
                                "type": "minecraft:enchant_randomly",
                                "options": expected_options,
                                "only_compatible": False,
                            }
                            or pass_functions[1] != {
                                "type": "minecraft:set_enchantments",
                                "enchantments": {ENCHANT_MARKER: 1},
                                "add": True,
                            }):
                        fail(key + ": reservoir branch must draw one slot alternative and increment the marker")
                    for chosen, probability in slot_states.items():
                        if len(chosen) == selected:
                            next_states[chosen] += probability * (1 - chance)
                            next_states[chosen + (index,)] += probability * chance
                for chosen, probability in slot_states.items():
                    if not low <= len(chosen) <= high:
                        next_states[chosen] += probability
                states = {chosen: probability for chosen, probability in next_states.items() if probability}
            if cursor != len(remaining_branches):
                fail(key + ": shared enchantment modifier has unexpected extra branches")
            if any(len(chosen) != k for chosen in states):
                fail(key + ": reservoir can finish with a number of enchantments other than " + str(k))
            import math
            support = math.comb(n, k)
            if len(states) != support:
                fail(key + ": reservoir reaches " + str(len(states)) + " subsets, expected " + str(support))
            if any(probability != Fraction(1, support) for probability in states.values()):
                fail(key + ": reservoir does not assign equal probability to every " + str(k) + "-slot subset")
            checked += 1
    STATS["enchant_modifier_files"] = len(checked_keys)
    STATS["enchant_sampler_slots"] = slot_counts
    STATS["enchant_trident_exclusive_trio"] = True


def condition_probs(entries):
    total = sum(Fraction(e.get("weight", 1)) for e in entries)
    return [Fraction(e.get("weight", 1), 1) / total for e in entries]


def check_integer_uniforms(docs):
    found = []
    native_food_counts = []
    native_block_counts = []

    def visit(node, where):
        if isinstance(node, dict):
            if (node.get("type") == "minecraft:uniform"
                    and isinstance(node.get("min"), int)
                    and isinstance(node.get("max"), int)):
                normalized_where = where.replace("\\", "/")
                is_food_count = (normalized_where.startswith("data/pubb/loot_table/tint/food/")
                                 and ".count" in normalized_where)
                is_block_count = (
                    ".count" in normalized_where
                    and (normalized_where.startswith("data/pubb/loot_table/offer/block/")
                         or normalized_where.startswith("data/pubb/loot_table/offer/carepackage/bulk/block.json")),
                )
                if is_food_count:
                    native_food_counts.append(where)
                elif is_block_count:
                    native_block_counts.append(where)
                else:
                    found.append(where)
            for key, value in node.items():
                visit(value, where + "." + str(key))
        elif isinstance(node, list):
            for index, value in enumerate(node):
                visit(value, where + "[" + str(index) + "]")

    for path in DATA.rglob("*.json"):
        try:
            obj = load(path)
        except (OSError, json.JSONDecodeError) as exc:
            fail(str(path.relative_to(ROOT)) + ": cannot parse JSON while scanning integer random providers: " + str(exc))
            continue
        visit(obj, str(path.relative_to(ROOT)))
    if found:
        for where in found[:12]:
            fail(where + ": integer minecraft:uniform provider must be expanded to equal-weight outcomes (food set_count is the sole exception)")
        if len(found) > 12:
            fail(str(len(found) - 12) + " additional integer uniform providers remain")
    STATS["integer_uniform_providers"] = len(found)
    STATS["native_food_count_uniforms"] = len(native_food_counts)
    STATS["native_block_count_uniforms"] = len(native_block_counts)


def check_static_integer_pmfs():
    checked = 0
    material_count_families = 0
    for base in MATERIAL_TINT_BASES:
        path = LT / "tainted" / (base + ".json")
        try:
            obj = load(path)
            pool = obj["pools"][0]
            entries = pool["entries"]
            counts = [next(m["count"] for m in mods(entry) if mtype(m) == "set_count")
                      for entry in entries]
            weights = [Fraction(entry.get("weight", 1)) for entry in entries]
        except (OSError, KeyError, IndexError, StopIteration, TypeError, json.JSONDecodeError) as exc:
            fail(str(path.relative_to(ROOT)) + ": cannot read static quantity family: " + str(exc))
            continue
        if pool.get("rolls") != 1 or counts != list(range(1, 7)) or weights != [Fraction(1)] * 6:
            fail(str(path.relative_to(ROOT)) + ": tainted stack counts must be equal-weight outcomes 1 through 6")
        checked += 1

    # Non-metal raw materials: one plain weighted pool per tier.  Each roll is
    # independent; normal:iridescent is always 9:1 and empty tunes E[pieces].
    material_mean_error = Fraction(0)
    material_tint_error = Fraction(0)
    material_ratio_error = Fraction(0)
    material_rolls = {}
    material_expected = {}
    for tier, kmax in (("rare", 4), ("epic", 8), ("legendary", 12)):
        where = "material/" + tier
        table = build_material(tier)
        profile = MATERIAL_POOLS[tier]
        if len(table.get("pools", [])) != 1:
            fail(where + ": material must be one plain weighted pool")
            continue
        pool = table["pools"][0]
        entries = pool.get("entries", [])
        if pool.get("rolls") != kmax or profile["rolls"] != kmax:
            fail(where + f": material pool must roll exactly {kmax} independent times")
        if len(entries) != 2 * len(MATERIAL_TINT_BASES) + 1:
            fail(where + ": expected exactly 16 normal + 16 iridescent + 1 empty entries")
            continue
        normal = {}
        tainted = {}
        empty_w = []
        valid = True
        for e in entries:
            if e.get("type") == "minecraft:empty":
                empty_w.append(Fraction(e.get("weight", 0)))
                continue
            if e.get("type") != "minecraft:item":
                fail(where + ": only direct native items and one empty placeholder are allowed, got " + repr(e.get("type")))
                valid = False
                continue
            base = item_base_name(e)
            if base not in MATERIAL_TINT_BASES or e.get("name") != "minecraft:" + base:
                fail(where + ": unexpected material item " + repr(e.get("name")))
                valid = False
                continue
            c = item_components(e)
            weight = Fraction(e.get("weight", 0))
            if weight <= 0:
                fail(where + ": material weight must be positive")
                valid = False
            counts = [m for m in mods(e) if mtype(m) == "set_count"]
            if counts:
                fail(where + ": each roll produces one count-1 item; set_count is forbidden on material entries")
                valid = False
            lore = c.get("lore", [])
            if "custom_data" in c:
                if c.get("custom_data") != {"rims_tint": base} or base in tainted:
                    fail(where + ": invalid or duplicate iridescent entry for " + base)
                    valid = False
                    continue
                if not lore or lore[-1].get("text") != CAT_LABEL["material"] or lore[-2].get("text") != RARE_LABEL["iridescent"]:
                    fail(where + ": iridescent material missing IRIDESCENT/material stamps: " + base)
                    valid = False
                tainted[base] = weight
            else:
                if base in normal:
                    fail(where + ": duplicate normal entry for " + base)
                    valid = False
                    continue
                if not lore or lore[-1].get("text") != CAT_LABEL["material"] or lore[-2].get("text") != RARE_LABEL[tier]:
                    fail(where + ": normal material missing tier/material stamps: " + base)
                    valid = False
                normal[base] = weight
        if not valid:
            continue
        if set(normal) != set(MATERIAL_TINT_BASES) or set(tainted) != set(MATERIAL_TINT_BASES):
            fail(where + ": material pool must contain all 16 normal and all 16 iridescent bases exactly once")
            continue
        if len(empty_w) != 1 or empty_w[0] <= 0:
            fail(where + ": material pool must contain exactly one positive empty placeholder")
            continue
        total = sum(normal.values()) + sum(tainted.values()) + empty_w[0]
        if total > WEIGHT_SUM_LIMIT:
            fail(where + ": material pool weight total exceeds safe integer range")
        for base in MATERIAL_TINT_BASES:
            if normal[base] * profile["iridescent"] != tainted[base] * profile["normal"]:
                fail(where + ": normal:iridescent weight is not 9:1 for " + base)
            err = abs(tainted[base] / (normal[base] + tainted[base]) - Fraction(1, 10))
            material_ratio_error = max(material_ratio_error, err)
        if len(set(normal.values())) != 1 or len(set(tainted.values())) != 1:
            fail(where + ": all 16 bases must share one normal weight and one iridescent weight")
        if empty_w[0] != profile["empty"] or next(iter(normal.values())) != profile["normal"]:
            fail(where + ": material pool weights differ from the locked profile")
        # Exact distribution of one material hit: X ~ Binomial(R, p_item).
        p_item = Fraction(sum(normal.values()) + sum(tainted.values()), total)
        p_tint = Fraction(sum(tainted.values()), total)
        mean = kmax * p_item
        tint_mean = kmax * p_tint
        target_mean = Fraction(kmax + 1, 2)
        material_mean_error = max(material_mean_error, abs(mean - target_mean))
        material_tint_error = max(material_tint_error, abs(tint_mean - Fraction(target_mean, 10)))
        if abs(mean - target_mean) > Fraction(1, 100000):
            fail(where + f": expected pieces per material hit {float(mean):.6f} != {float(target_mean):.1f}")
        if abs(tint_mean - Fraction(target_mean, 10)) > Fraction(1, 100000):
            fail(where + f": expected iridescent pieces per hit {float(tint_mean):.6f} != {float(target_mean/10):.3f}")
        material_rolls[tier] = kmax
        material_expected[tier] = float(mean)
        material_count_families += 1
    care_pool = build_material("legendary", care=True)["pools"][0]
    legend_pool = build_material("legendary")["pools"][0]
    if care_pool.get("rolls") != CARE_MATERIAL_ROLLS or CARE_MATERIAL_ROLLS != 8:
        fail("carepackage material pool must roll exactly 8 times")
    if care_pool.get("entries") != legend_pool.get("entries"):
        fail("carepackage material pool must keep the legendary weights/entries")
    care_total = sum(Fraction(e.get("weight", 0)) for e in care_pool.get("entries", []))
    care_items = sum(Fraction(e.get("weight", 0)) for e in care_pool.get("entries", []) if e.get("type") == "minecraft:item")
    care_mean = Fraction(CARE_MATERIAL_ROLLS * care_items, care_total)
    if abs(care_mean - Fraction(13, 3)) > Fraction(1, 100000):
        fail("carepackage material expected pieces must equal 8*13/24 = 13/3")
    material_rolls["carepackage"] = CARE_MATERIAL_ROLLS
    material_expected["carepackage"] = float(care_mean)
    STATS["material_pool_rolls"] = material_rolls
    STATS["material_pool_expected_pieces"] = material_expected
    STATS["material_pool_max_mean_error"] = float(material_mean_error)
    STATS["material_pool_max_tint_mean_error"] = float(material_tint_error)
    STATS["material_pool_max_ratio_error"] = float(material_ratio_error)

    c4_path = LT / "artifact" / "c4.json"
    try:
        c4 = load(c4_path)
        c4_count = next(m["count"] for m in mods(c4["pools"][1]["entries"][0])
                        if mtype(m) == "set_count")
        if c4_count != 16:
            fail(str(c4_path.relative_to(ROOT)) + ": fixed count must remain 16")
    except (OSError, KeyError, IndexError, StopIteration, TypeError, json.JSONDecodeError) as exc:
        fail(str(c4_path.relative_to(ROOT)) + ": cannot read fixed-count artifact entry: " + str(exc))

    ssg_path = LT / "artifact" / "showcase" / "ssg_8000_arrows.json"
    try:
        ssg = load(ssg_path)
        pool = ssg["pools"][0]
        entries = pool["entries"]
        counts = [next(m["count"] for m in mods(entry) if mtype(m) == "set_count")
                  for entry in entries]
        weights = [Fraction(entry.get("weight", 1)) for entry in entries]
        parent = load(LT / "artifact" / "showcase" / "ssg_8000.json")
        arrow_ref = parent["pools"][0]["entries"][0]["children"][1]
        if (pool.get("rolls") != 1 or counts != list(range(8, 17))
                or weights != [Fraction(1)] * 9
                or arrow_ref.get("type") != "minecraft:loot_table"
                or arrow_ref.get("value") != "pubb:artifact/showcase/ssg_8000_arrows"):
            fail(str(ssg_path.relative_to(ROOT)) + ": arrow counts must be equal-weight outcomes 8 through 16")
    except (OSError, KeyError, IndexError, StopIteration, TypeError, json.JSONDecodeError) as exc:
        fail(str(ssg_path.relative_to(ROOT)) + ": cannot read static arrow quantity family: " + str(exc))
    artifact_helper_path = LT / "artifact" / "showcase" / "ssg_8000_arrows_artifact.json"
    try:
        artifact_helper = load(artifact_helper_path)
        artifact_entries = artifact_helper["pools"][0]["entries"]
        artifact_counts = [next(m["count"] for m in mods(entry) if mtype(m) == "set_count")
                           for entry in artifact_entries]
        artifact_weights = [Fraction(entry.get("weight", 1)) for entry in artifact_entries]
        if (artifact_counts != list(range(8, 17))
                or artifact_weights != [Fraction(1)] * 9):
            fail(str(artifact_helper_path.relative_to(ROOT))
                 + ": stamped arrows must preserve equal-weight counts 8 through 16")
    except (OSError, KeyError, IndexError, StopIteration, TypeError, json.JSONDecodeError) as exc:
        fail(str(artifact_helper_path.relative_to(ROOT)) + ": cannot read stamped arrow quantity family: " + str(exc))
    STATS["static_integer_quantity_families"] = checked + 3
    STATS["material_stack_count_families"] = material_count_families


def check_integer_uniform_pmfs(design_docs, actual_docs):
    count_audits = 0
    roll_audits = 0

    def integer_count_specs(entry):
        specs = []
        for index, modifier in enumerate(mods(entry)):
            count = modifier.get("count") if mtype(modifier) == "set_count" else None
            if (isinstance(count, dict)
                    and count.get("type") == "minecraft:uniform"
                    and isinstance(count.get("min"), int)
                    and isinstance(count.get("max"), int)):
                specs.append((index, count["min"], count["max"]))
        return specs

    def signature(entry, indexes):
        normalized = copy.deepcopy(entry)
        normalized.pop("weight", None)
        modifiers = mods(normalized)
        for index in indexes:
            if index >= len(modifiers) or mtype(modifiers[index]) != "set_count":
                return None
            modifiers[index]["count"] = "__integer_uniform__"
        setmods(normalized, modifiers)
        return json.dumps(normalized, sort_keys=True, ensure_ascii=False, separators=(",", ":"))

    def verify_count_families(source_entries, target_entries, where):
        nonlocal count_audits
        groups = defaultdict(list)
        for source_entry in source_entries:
            specs = integer_count_specs(source_entry)
            if specs:
                indexes = [index for index, _, _ in specs]
                groups[(tuple(indexes), signature(source_entry, indexes))].append((source_entry, specs))
        for (indexes, source_sig), sources in groups.items():
            count_audits += 1
            want = defaultdict(Fraction)
            for source_entry, specs in sources:
                choices = list(product(*(range(low, high + 1) for _, low, high in specs)))
                source_weight = Fraction(source_entry.get("weight", 1))
                for values in choices:
                    want[values] += source_weight / len(choices)
            got = defaultdict(Fraction)
            for candidate in target_entries:
                if not isinstance(candidate, dict) or candidate.get("type") != "minecraft:item":
                    continue
                if signature(candidate, indexes) != source_sig:
                    continue
                modifiers = mods(candidate)
                values = tuple(modifiers[index].get("count") for index in indexes)
                if all(isinstance(value, int) for value in values):
                    got[values] += Fraction(candidate.get("weight", 1))
            if set(got) != set(want):
                fail(where + ": expanded count outcomes differ from integer-uniform support; expected "
                     + repr(sorted(want)) + ", got " + repr(sorted(got)))
                continue
            want_total = sum(want.values())
            got_total = sum(got.values())
            if any(abs(want[value] / want_total - got[value] / got_total) > Fraction(1, WEIGHT_QUANTIZE_TOTAL)
                   for value in want):
                fail(where + ": expanded integer outcomes differ from their designed probability mass")

    def walk_nested_counts(entry, data_rel, path, where, actual_docs):
        if not isinstance(entry, dict):
            return
        for index, child in enumerate(entry.get("children", [])):
            child_where = where + ".children[" + str(index) + "]"
            child_path = path + ".children." + str(index)
            specs = integer_count_specs(child)
            if specs:
                digest = hashlib.sha256((data_rel + "#nested#" + child_path).encode("utf-8")).hexdigest()[:16]
                helper = actual_docs.get("internal/count/" + digest)
                if not isinstance(helper, dict):
                    fail(child_where + ": no generated count-helper table found")
                else:
                    pools = helper.get("pools", [])
                    helper_source = copy.deepcopy(child)
                    for field in ("weight", "quality", "conditions"):
                        helper_source.pop(field, None)
                    verify_count_families([helper_source],
                                          pools[0].get("entries", []) if len(pools) == 1 else [],
                                          child_where)
            walk_nested_counts(child, data_rel, child_path, child_where, actual_docs)

    for key, design_obj in design_docs.items():
        if not isinstance(design_obj, dict) or not isinstance(design_obj.get("pools"), list):
            continue
        actual_obj = actual_docs.get(key)
        if not isinstance(actual_obj, dict):
            continue
        data_rel = expected_path(key).relative_to(DATA).as_posix()
        for pool_index, source_pool in enumerate(design_obj["pools"]):
            source_rolls = source_pool.get("rolls")
            actual_pool = actual_obj.get("pools", [])[pool_index] if pool_index < len(actual_obj.get("pools", [])) else {}
            target_entries = actual_pool.get("entries", [])
            if (isinstance(source_rolls, dict)
                    and source_rolls.get("type") == "minecraft:uniform"
                    and isinstance(source_rolls.get("min"), int)
                    and isinstance(source_rolls.get("max"), int)):
                low, high = source_rolls["min"], source_rolls["max"]
                if low == high:
                    if actual_pool.get("rolls") != low:
                        fail(key + ": fixed integer roll provider did not collapse to its constant")
                else:
                    roll_audits += 1
                    if actual_pool.get("rolls") != 1 or len(target_entries) != high - low + 1:
                        fail(key + ": integer-uniform rolls did not become one equal-weight choice per outcome")
                    elif len({entry.get("weight") for entry in target_entries}) != 1:
                        fail(key + ": integer-uniform roll outcomes have unequal weights")
                    else:
                        helper_id = None
                        for count, group in zip(range(low, high + 1), target_entries):
                            children = group.get("children", [])
                            refs = [child.get("value") for child in children
                                    if child.get("type") == "minecraft:loot_table"]
                            if (group.get("type") != "minecraft:group" or len(children) != count
                                    or len(refs) != count or len(set(refs)) != 1
                                    or not refs[0].startswith("pubb:internal/rolls/")):
                                fail(key + ": roll outcome " + str(count) + " is not encoded as that many helper-table draws")
                                continue
                            if helper_id is None:
                                helper_id = refs[0]
                            elif helper_id != refs[0]:
                                fail(key + ": roll-count alternatives do not share their single-draw helper")
                        if helper_id:
                            helper_key = helper_id.split(":", 1)[1]
                            helper_obj = actual_docs.get(helper_key)
                            if (not isinstance(helper_obj, dict)
                                    or len(helper_obj.get("pools", [])) != 1
                                    or helper_obj["pools"][0].get("rolls") != 1):
                                fail(key + ": roll helper must make exactly one original pool draw")
                            else:
                                target_entries = helper_obj["pools"][0].get("entries", [])
            is_native_block_count = (
                data_rel.startswith("pubb/loot_table/offer/block/")
                or data_rel == "pubb/loot_table/offer/carepackage/bulk/block.json"
            )
            if not data_rel.startswith("pubb/loot_table/tint/food/") and not is_native_block_count:
                verify_count_families(source_pool.get("entries", []), target_entries,
                                      key + ".pools[" + str(pool_index) + "]")
            for entry_index, source_entry in enumerate(source_pool.get("entries", [])):
                walk_nested_counts(source_entry, data_rel,
                                   "pool." + str(pool_index) + ".entry." + str(entry_index),
                                   key + ".pools[" + str(pool_index) + "].entries[" + str(entry_index) + "]",
                                   actual_docs)
    STATS["uniform_count_pmfs"] = count_audits
    STATS["uniform_roll_pmfs"] = roll_audits


def check_pool_shapes(docs):
    npools = 0
    for key, obj in docs.items():
        if not isinstance(obj, dict) or obj.get("type") != "minecraft:generic":
            fail(key + ": root type is not minecraft:generic")
            continue
        pools = obj.get("pools")
        if not isinstance(pools, list) or not pools:
            fail(key + ": no pools")
            continue
        for pi, pool in enumerate(pools):
            npools += 1
            where = key + ".pools[" + str(pi) + "]"
            rolls = pool.get("rolls")
            if isinstance(rolls, int):
                if rolls < 1:
                    fail(where + ": rolls must be positive")
            elif isinstance(rolls, dict) and rolls.get("type") == "minecraft:constant":
                if not isinstance(rolls.get("value"), int) or rolls["value"] < 1:
                    fail(where + ": invalid constant rolls " + repr(rolls))
            else:
                fail(where + ": missing or invalid rolls " + repr(rolls))
            entries = pool.get("entries")
            if not isinstance(entries, list) or not entries:
                fail(where + ": no entries")
                continue
            pool_total = 0
            for ei, e in enumerate(entries):
                w = e.get("weight")
                if type(w) is not int or w <= 0:
                    fail(where + ".entries[" + str(ei) + "]: weight is not a positive integer: " + repr(w))
                else:
                    pool_total += w
                if e.get("type") == "minecraft:loot_table":
                    if not isinstance(e.get("value"), str) or not e["value"].startswith("pubb:"):
                        fail(where + ".entries[" + str(ei) + "]: bad ref value")
                elif e.get("type") not in ("minecraft:item", "minecraft:empty", "minecraft:group", "minecraft:alternatives", "minecraft:sequence"):
                    fail(where + ".entries[" + str(ei) + "]: unexpected entry type " + repr(e.get("type")))
                if "quality" in e and not isinstance(e.get("quality"), int):
                    fail(where + ".entries[" + str(ei) + "]: invalid quality")
            # Vanilla LootPool accumulates entry weights in a Java int before
            # nextInt(totalWeight).  A total above 2^31-1 wraps negative and
            # makes opening the table throw (an empty-looking box).  We require
            # a stricter bound so future edits cannot approach the cliff.
            if pool_total <= 0 or pool_total > WEIGHT_SUM_LIMIT or pool_total > 2**31 - 1:
                fail(where + ": total entry weight is outside the safe int32 range: " + str(pool_total))
            STATS["max_pool_weight_total"] = max(STATS.get("max_pool_weight_total", 0), pool_total)
    STATS["pools"] = npools


def check_weight_audits():
    """Verify bounded quantization preserved every design share."""
    if not WEIGHT_AUDITS:
        fail("weight audit: expected at least one quantized design pool")
        return
    worst_error = Fraction(0)
    for fs, iw in WEIGHT_AUDITS:
        total = sum(iw)
        if total > WEIGHT_SUM_LIMIT:
            fail("weight audit: quantized total exceeds the configured safe limit: " + str(total))
        sf = sum(fs)
        for f, w in zip(fs, iw):
            err = abs(Fraction(w, total) - f / sf)
            worst_error = max(worst_error, err)
            if err > Fraction(1, WEIGHT_QUANTIZE_TOTAL):
                fail("weight audit: quantization share error exceeds one target unit: " + str(err))
    STATS["quantized_design_pools"] = len(WEIGHT_AUDITS)
    STATS["max_weight_quantization_error"] = float(worst_error)


def check_blocks(docs):
    """Verify shared tool-class groups, complete 27 infinite blocks and 1..32 stacks."""
    wanted_count = {"type": "minecraft:uniform", "min": 1, "max": 32}
    for group in BLOCK_GROUP_ORDER:
        key = "offer/block/" + group
        obj = docs.get(key)
        if not isinstance(obj, dict):
            fail(key + ": missing shared block-group table")
            continue
        pools = obj.get("pools", [])
        if len(pools) != 1 or pools[0].get("rolls") != 1:
            fail(key + ": shared block group must be one rolls-1 pool")
            continue
        entries = pools[0].get("entries", [])
        if any(e.get("type") != "minecraft:item" for e in entries):
            fail(key + ": shared block group must contain only direct items")
            continue
        normal = {}
        infinite = {}
        for entry in entries:
            base = item_base_name(entry)
            custom_data = comps_of(entry).get("minecraft:custom_data", {})
            is_infinite = (isinstance(custom_data, dict)
                           and custom_data.get("rims_infinite") == "block")
            if is_infinite:
                if base in infinite:
                    fail(key + ": duplicate infinite block candidate " + base)
                    continue
                infinite[base] = entry
            else:
                if base in normal:
                    fail(key + ": duplicate ordinary block candidate " + base)
                    continue
                normal[base] = entry
        wanted_normal = BLOCK_GROUPS[group]["normal"]
        wanted_infinite = BLOCK_GROUPS[group]["infinite"]
        if set(normal) != set(wanted_normal):
            fail(key + ": ordinary candidates differ from locked " + group + " group")
        if set(infinite) != set(wanted_infinite):
            fail(key + ": infinite candidates differ from explicit " + group + " mapping; missing "
                 + repr(sorted(set(wanted_infinite) - set(infinite))))
        for base, entry in normal.items():
            if count_of(entry) != wanted_count:
                fail(key + ": " + base + " stack count must be native uniform 1..32, got " + repr(count_of(entry)))
            lore = lore_of(entry)
            if not lore or lore[-1].get("text") != CAT_LABEL["block"]:
                fail(key + ": " + base + " is missing its Block category stamp")
            if any(isinstance(line, dict) and line.get("text") in RARE_LABEL.values() for line in lore):
                fail(key + ": ordinary block " + base + " must not carry a tier rarity stamp")
        for base, entry in infinite.items():
            stem = wanted_infinite.get(base)
            if stem is None:
                continue
            source = read_stock("pubb:artifact/infinite/" + stem)
            actual = copy.deepcopy(entry)
            actual.pop("weight", None)
            actual.pop("quality", None)
            if actual != source:
                fail(key + ": infinite block " + base + " lost its source components/identity")
            if count_of(entry) != 1:
                fail(key + ": infinite block " + base + " must remain a single item")
        if normal and infinite:
            nw = {Fraction(e.get("weight", 1)) for e in normal.values()}
            iw = {Fraction(e.get("weight", 1)) for e in infinite.values()}
            if len(nw) != 1 or len(iw) != 1:
                fail(key + ": ordinary/infinite weights must each be uniform inside the group")
            elif next(iter(nw)) != next(iter(iw)) * 10:
                fail(key + ": infinite weight must stay exactly one tenth of an ordinary block")
    for tier in TIERS:
        key = "offer/" + tier + "/block"
        obj = docs.get(key)
        if not isinstance(obj, dict):
            fail(key + ": missing tier block offer")
            continue
        pools = obj.get("pools", [])
        if len(pools) != 1 or pools[0].get("rolls") != 1:
            fail(key + ": tier block offer must be one rolls-1 pool")
            continue
        entries = pools[0].get("entries", [])
        refs = [e for e in entries if e.get("type") == "minecraft:loot_table"]
        empties = [e for e in entries if e.get("type") == "minecraft:empty"]
        if len(refs) != len(BLOCK_GROUP_ORDER) or len(empties) != 1 or len(entries) != len(refs) + 1:
            fail(key + ": must contain four shared group references plus one empty")
            continue
        if {e.get("value") for e in refs} != {"pubb:offer/block/" + g for g in BLOCK_GROUP_ORDER}:
            fail(key + ": must reference exactly the four shared block groups")
        total = sum(Fraction(e.get("weight", 1)) for e in entries)
        if abs(Fraction(empties[0].get("weight", 1), total) - Fraction(15, 100)) > Fraction(1, WEIGHT_QUANTIZE_TOTAL):
            fail(key + ": empty outcome must be 15% within weight-quantization tolerance")
        nonempty = sum(Fraction(e.get("weight", 1)) for e in refs)
        share_total = sum(BLOCK_SHARES[tier].values())
        for ref in refs:
            group = ref.get("value", "").rsplit("/", 1)[-1]
            if abs(Fraction(ref.get("weight", 1), nonempty) - Fraction(BLOCK_SHARES[tier][group], share_total)) > Fraction(1, WEIGHT_QUANTIZE_TOTAL):
                fail(key + ": group share changed for " + group)
    care_key = "offer/carepackage/bulk/block"
    care = docs.get(care_key)
    if not isinstance(care, dict):
        fail(care_key + ": missing airdrop ordinary block table")
    else:
        cpools = care.get("pools", [])
        if len(cpools) != 1 or cpools[0].get("rolls") != CARE_BULK_ROLLS[0]:
            fail(care_key + ": airdrop block must keep its two-roll single-stack pool")
        else:
            entries = cpools[0].get("entries", [])
            if len(entries) != len(BLOCK_NAMES) or any(e.get("type") != "minecraft:item" for e in entries):
                fail(care_key + ": airdrop block must contain exactly the 160 ordinary blocks once")
            else:
                probs = condition_probs(entries)
                by_base = {}
                for entry, prob in zip(entries, probs):
                    base = item_base_name(entry)
                    if base in by_base or base not in BLOCK_NAMES:
                        fail(care_key + ": invalid or duplicate ordinary block " + base)
                        continue
                    by_base[base] = prob
                    if comps_of(entry).get("minecraft:custom_data", {}).get("rims_infinite") == "block":
                        fail(care_key + ": infinite block leaked into airdrop ordinary block pool: " + base)
                    if count_of(entry) != wanted_count:
                        fail(care_key + ": " + base + " stack count must be native uniform 1..32")
                    lore = lore_of(entry)
                    if not lore or lore[-1].get("text") != CAT_LABEL["block"]:
                        fail(care_key + ": " + base + " is missing its Block category stamp")
                    if len(lore) < 2 or lore[-2].get("text") != RARE_LABEL["legendary"]:
                        fail(care_key + ": ordinary airdrop block must carry the legendary stamp")
                if set(by_base) != BLOCK_NAMES:
                    fail(care_key + ": ordinary block coverage differs from the 160-block set")
                share_total = sum(BLOCK_SHARES["legendary"].values())
                for group in BLOCK_GROUP_ORDER:
                    names = BLOCK_GROUPS[group]["normal"]
                    for base in names:
                        if base in by_base and abs(by_base[base] - Fraction(BLOCK_SHARES["legendary"][group], share_total * len(names))) > Fraction(1, WEIGHT_QUANTIZE_TOTAL):
                            fail(care_key + ": ordinary airdrop group/branch probability changed for " + base)
    STATS["block_groups"] = {g: {"normal": len(BLOCK_GROUPS[g]["normal"]), "infinite": len(BLOCK_GROUPS[g]["infinite"])} for g in BLOCK_GROUP_ORDER}
    STATS["block_ordinary_candidates"] = len(BLOCK_NAMES)
    STATS["block_infinite_candidates"] = sum(len(BLOCK_GROUPS[g]["infinite"]) for g in BLOCK_GROUP_ORDER)


def check_high_level_tables(docs):
    for tier in TIERS:
        for category in ALL_CATEGORIES:
            if category == "material":
                # Material is a self-contained repeated-roll pool whose empty
                # weight is part of the distribution, not a separate 15% wrapper.
                continue
            key = "offer/" + tier + "/" + category
            obj = docs.get(key)
            if not obj:
                continue
            for pool_index, pool in enumerate(obj.get("pools", [])):
                entries = pool.get("entries", [])
                total = sum(Fraction(e.get("weight", 1)) for e in entries)
                added_empty = [Fraction(e.get("weight", 0), total) for e in entries
                               if e.get("type") == "minecraft:empty"
                               and abs(Fraction(e.get("weight", 0), total) - Fraction(15, 100)) <= Fraction(1, 100000)]
                if len(added_empty) != 1:
                    fail(key + ": pool " + str(pool_index) + " must include one additional empty outcome at exactly 15%")

    for offer_tier in TIERS + ("carepackage",):
        source_tier = "legendary" if offer_tier == "carepackage" else offer_tier
        key = "offer/" + offer_tier + "/metal"
        obj = docs.get(key)
        if not obj:
            continue
        pools = obj.get("pools", [])
        if len(pools) != 1 or pools[0].get("rolls") != 1:
            fail(key + ": guaranteed metal offer must be one rolls-1 pool")
            continue
        entries = pools[0].get("entries", [])
        want = METAL_WEIGHTS[source_tier]
        mapping = {item_base_name(e): e for e in entries if e.get("type") == "minecraft:item"}
        if set(mapping) != set(want) or len(entries) != len(want):
            fail(key + ": must select exactly the four tier-specific metal materials")
            continue
        total = sum(want.values())
        for name, weight in want.items():
            e = mapping[name]
            if Fraction(e.get("weight", 0), sum(x.get("weight", 0) for x in entries)) != Fraction(weight, total):
                fail(key + ": relative metal weight changed for " + name)
            max_count = metal_count_max(source_tier, name)
            if count_of(e) != {"type": "minecraft:uniform", "min": 1, "max": max_count}:
                fail(key + ": " + name + " stack count must be uniform 1.." + str(max_count))

    # The shared ordinary/infinite block groups and tier references are
    # checked by check_blocks() against the actual generated tables.

    # One guaranteed metal draw is followed by a weighted, capped category-count pattern.
    for tier in TIERS:
        key = "tier/" + tier
        obj = docs.get(key)
        if not obj:
            continue
        pools = obj.get("pools", [])
        if len(pools) != 2:
            fail(key + ": must have two pools (guaranteed metal and category-count selector)")
            continue
        if pools[0] != {"rolls": 1, "entries": [as_ref("pubb:offer/" + tier + "/metal", 1)]}:
            fail(key + ": first pool must guarantee one tier-specific metal-material draw")
        selector = pools[1]
        if selector.get("rolls") != 1:
            fail(key + ": category-count selector must roll once")
        patterns = category_count_patterns(tier)
        entries = selector.get("entries", [])
        mapping = {e.get("value"): e for e in entries if e.get("type") == "minecraft:loot_table"}
        pattern_ids = {pattern_id for pattern_id, _, _ in patterns}
        if len(entries) != len(patterns) or set(mapping) != {
                "pubb:offer/" + tier + "/category_counts/" + pattern_id for pattern_id in pattern_ids}:
            fail(key + ": selector must contain every valid capped category-count pattern exactly once")
            continue
        total_actual_weight = sum(e.get("weight", 0) for e in entries)
        total_design_weight = sum(weight for _, _, weight in patterns)
        for pattern_id, counts, design_weight in patterns:
            reference = "pubb:offer/" + tier + "/category_counts/" + pattern_id
            actual_weight = Fraction(mapping[reference].get("weight", 0), total_actual_weight)
            if abs(actual_weight - design_weight / total_design_weight) > Fraction(1, WEIGHT_QUANTIZE_TOTAL):
                fail(key + ": pattern selector probability changed for " + pattern_id)
            pattern_key = "offer/" + tier + "/category_counts/" + pattern_id
            pattern = docs.get(pattern_key)
            expected_counts = dict(zip(ALL_CATEGORIES, counts))
            if pattern is None:
                fail(pattern_key + ": missing category-count table")
                continue
            expected_pool_counts = {cat: count for cat, count in expected_counts.items() if count}
            actual_pool_counts = {}
            for pool in pattern.get("pools", []):
                ref_entries = pool.get("entries", [])
                if len(ref_entries) != 1 or ref_entries[0].get("type") != "minecraft:loot_table":
                    fail(pattern_key + ": each category pool must contain one category route")
                    continue
                category = ref_entries[0].get("value", "").rsplit("/", 1)[-1]
                actual_pool_counts[category] = pool.get("rolls")
            if actual_pool_counts != expected_pool_counts or sum(actual_pool_counts.values()) != CATEGORY_DRAWS[tier]:
                fail(pattern_key + ": category draws must total " + str(CATEGORY_DRAWS[tier])
                     + " with no category above two")
    # The airdrop always rolls artifact, supplies, and metal independently.
    cp = docs.get("tier/carepackage")
    if cp:
        pools = cp.get("pools", [])
        if len(pools) != 3:
            fail("tier/carepackage: must have three pools (artifact, supplies, metal)")
        else:
            for pi, (p, target) in enumerate(zip(pools, ("artifact", "supplies", "metal"))):
                want = {"rolls": 1, "entries": [as_ref("pubb:offer/carepackage/" + target, 1)]}
                if p != want:
                    fail("tier/carepackage: pool " + str(pi) + " must independently draw " + target)

    # Roll promotion routes (18 files) and their exact probabilities.
    for start in ("rare", "epic"):
        for cat in ALL_CATEGORIES:
            key = "roll/" + start + "/" + cat
            obj = docs.get(key)
            if not obj:
                continue
            if len(obj.get("pools", [])) != 1 or obj["pools"][0].get("rolls") != 1:
                fail(key + ": roll must have one pool with rolls 1")
                continue
            es = obj["pools"][0].get("entries", [])
            mapping = {e.get("value"): e.get("weight") for e in es if e.get("type") == "minecraft:loot_table"}
            if start == "rare":
                want_ids = ["pubb:offer/rare/" + cat, "pubb:offer/epic/" + cat, "pubb:offer/legendary/" + cat]
                want_w = [90, 9, 1]
            else:
                want_ids = ["pubb:offer/epic/" + cat, "pubb:offer/legendary/" + cat]
                want_w = [90, 10]
            if set(mapping) != set(want_ids):
                fail(key + ": promotion destinations differ from locked routes")
                continue
            g = 0
            for w in want_w:
                g = gcd(g, w)
            for rid, w in zip(want_ids, want_w):
                if mapping[rid] != w // g:
                    fail(key + ": promotion weight for " + rid + " expected " + str(w // g) + ", got " + str(mapping[rid]))
            # Probability assertions from the unnormalised design weights.
            tot = sum(want_w)
            if start == "rare":
                if Fraction(want_w[0], tot) != Fraction(9, 10) or Fraction(want_w[1], tot) != Fraction(9, 100) or Fraction(want_w[2], tot) != Fraction(1, 100):
                    fail(key + ": internal route probability assertion failed")
            else:
                if Fraction(want_w[0], tot) != Fraction(9, 10) or Fraction(want_w[1], tot) != Fraction(1, 10):
                    fail(key + ": internal route probability assertion failed")
    STATS["roll_routes"] = 18

    # Each ordinary draw wrapper delegates the entire tier table once.
    for tier in TIERS:
        obj = docs.get("draw/" + tier)
        if not obj:
            continue
        pools = obj.get("pools", [])
        if len(pools) != 2:
            fail("draw/" + tier + ": expected category draws plus legacy pool")
            continue
        tier_pool, legacy = pools
        if tier_pool != {"rolls": 1, "entries": [as_ref("pubb:tier/" + tier, 1)]}:
            fail("draw/" + tier + ": first pool must delegate to the matching tier table once")
        check_legacy_pool("draw/" + tier, legacy)
    care = docs.get("draw/carepackage")
    if care:
        pools = care.get("pools", [])
        if len(pools) != 1 or pools[0].get("rolls") != 1:
            fail("draw/carepackage: must be one rolls-1 pool to tier/carepackage")
        else:
            es = pools[0].get("entries", [])
            if len(es) != 1 or es[0].get("value") != "pubb:tier/carepackage" or es[0].get("weight") != 1:
                fail("draw/carepackage: invalid tier reference")


def check_weapon_pool_weights(docs):
    """Lock the approved weapon budget independently of the expected-table builder."""
    material_shares = {
        "rare": {"wood": Fraction(3, 11), "gold": Fraction(3, 11), "stone": Fraction(2, 11),
                 "copper": Fraction(2, 11), "iron": Fraction(1, 11)},
        "epic": {"stone": Fraction(2, 7), "iron": Fraction(4, 7), "diamond": Fraction(1, 7)},
        "legendary": {"iron": Fraction(14, 22), "diamond": Fraction(7, 22), "netherite": Fraction(1, 22)},
    }
    for tier, shares in material_shares.items():
        key = "offer/" + tier + "/weapon"
        obj = docs.get(key)
        if not obj or len(obj.get("pools", [])) != 1:
            continue
        entries = obj["pools"][0].get("entries", [])
        raw = {}
        for entry in entries:
            if entry.get("type") == "minecraft:empty":
                continue
            if entry.get("type") != "minecraft:item" or not isinstance(entry.get("name"), str):
                fail(key + ": weapon pool contains a non-item entry")
                continue
            components = comps_of(entry)
            custom_data = components.get("minecraft:custom_data", components.get("custom_data", {}))
            custom_id = custom_data.get("id") if isinstance(custom_data, dict) else None
            name = short(custom_id) if isinstance(custom_id, str) else short(entry["name"])
            raw[name] = raw.get(name, Fraction(0)) + Fraction(entry.get("weight", 1))
        total = sum(raw.values())
        if total <= 0:
            fail(key + ": nonpositive total weight")
            continue
        actual = {name: weight / total for name, weight in raw.items()}
        rocket_ids = {name[4:] if name.startswith("ext_") else name for name in ROCKETS}
        want = {name: Fraction(5, 100 * len(ROCKETS)) for name in rocket_ids}
        want.update({"bow": Fraction(7, 100) * Fraction(2, 3),
                     "crossbow": Fraction(7, 100) * Fraction(1, 3)})
        for mat, share in shares.items():
            if mat == "diamond" and tier != "rare":
                subtypes = {"sword": Fraction(2, 5), "melee_spear": Fraction(1, 5),
                            "trident": Fraction(1, 5), "mace": Fraction(1, 5)}
            else:
                subtypes = {"sword": Fraction(2, 3), "melee_spear": Fraction(1, 3)}
            for kind, subshare in subtypes.items():
                if kind == "sword":
                    name = MATS_PREFIX[mat] + "_sword"
                elif kind == "melee_spear":
                    name = MATS_PREFIX[mat] + "_spear"
                else:
                    name = kind
                want[name] = Fraction(88, 100) * share * subshare
        if actual != want:
            fail(key + ": weapon probabilities differ from the approved 5% rockets / 7% bow-crossbow / 88% material budget; "
                 + "missing=" + repr(sorted(set(want) - set(actual)))
                 + " extra=" + repr(sorted(set(actual) - set(want))))
            for name in sorted(set(actual) & set(want)):
                if actual[name] != want[name]:
                    fail(key + ": " + name + " probability " + str(actual[name]) + ", expected " + str(want[name]))


def node_lamp_count(node):
    return sum(1 for _, e in iter_items(node, "") if comps_of(e).get("minecraft:custom_data", {}).get("rims_lamp") is True)


def check_legacy_pool(key, pool):
    where = key + " legacy pool"
    if not isinstance(pool, dict):
        fail(where + ": missing")
        return
    if pool.get("rolls") != 1:
        fail(where + ": rolls must be 1")
    es = pool.get("entries", [])
    nonempty = [e for e in es if e.get("type") != "minecraft:empty"]
    empty = [e for e in es if e.get("type") == "minecraft:empty"]
    if len(nonempty) != 11 or len(empty) != 1:
        fail(where + ": expected 11 legacy rewards + one empty entry, got " + str(len(nonempty)) + "+" + str(len(empty)))
        return
    total = sum(Fraction(e.get("weight", 0)) for e in es)
    hit = sum(Fraction(e.get("weight", 0)) for e in nonempty)
    if hit / total != Fraction(1, 50) or Fraction(empty[0].get("weight", 0), 1) / total != Fraction(49, 50):
        fail(where + ": legacy hit probability is not exactly 2% (got " + str(float(hit / total) * 100) + "%)")
    if any(e.get("weight") != 1 for e in nonempty) or empty[0].get("weight") != 539:
        fail(where + ": normalized legacy weights must be eleven 1s and empty 539")
    # The consumable lamp belongs to the legacy pool (11th entry) and appears once.
    lamps = []
    for e in nonempty:
        lamps.extend(list(iter_items(e, where)))
    lamp_leaves = [(w, e) for w, e in lamps if comps_of(e).get("minecraft:custom_data", {}).get("rims_lamp") is True]
    if len(lamp_leaves) != 1:
        fail(where + ": expected exactly one rims_lamp entry, found " + str(len(lamp_leaves)))
    if node_lamp_count(pool) != 1:
        fail(where + ": lamp leaf count is not one")
    STATS.setdefault("legacy_hit_percent", []).append(round(float(hit / total) * 100, 6))


def check_artifacts_rockets(docs):
    # Vanilla group/sequence entries emit only ONE child per roll, so multi-item
    # artifact bundles are weighted refs to two-pool helper tables.
    B = "pubb:internal/bundle/"
    c4 = docs.get("internal/bundle/c4_artifact")
    ssg = docs.get("internal/bundle/ssg_8000_artifact")
    def helper_pools(name, helper):
        if not isinstance(helper, dict):
            fail(name + ": missing two-pool artifact bundle helper")
            return None
        ps = helper.get("pools", [])
        if len(ps) != 2 or any(p.get("rolls") != 1 or len(p.get("entries", [])) != 1 for p in ps):
            fail(name + ": bundle must be two independent rolls-1 pools with one entry each")
            return None
        return ps
    ps = helper_pools("c4_artifact", c4)
    if ps is not None:
        a, g = ps[0]["entries"][0], ps[1]["entries"][0]
        if a.get("type") != "minecraft:item" or item_base_name(a) != "respawn_anchor" or g.get("type") != "minecraft:item" or item_base_name(g) != "glowstone_dust":
            fail("c4_artifact: must emit respawn_anchor and glowstone_dust together from two pools")
        for where, leaf in iter_items(c4, "internal/bundle/c4_artifact"):
            lore = lore_of(leaf)
            if not lore or len(lore) < 2 or lore[-1].get("text") != CAT_LABEL["artifact"] or lore[-2].get("text") != RARE_LABEL["artifact"]:
                fail("c4_artifact: wrong artifact stamp at " + where)
    ps = helper_pools("ssg_8000_artifact", ssg)
    if ps is not None:
        bow, arrows = ps[0]["entries"][0], ps[1]["entries"][0]
        if bow.get("type") != "minecraft:item" or item_base_name(bow) != "bow":
            fail("ssg_8000_artifact: first pool must emit the bow")
        if arrows.get("type") != "minecraft:loot_table" or arrows.get("value") != "pubb:artifact/showcase/ssg_8000_arrows_artifact":
            fail("ssg_8000_artifact: second pool must emit the artifact arrow bundle")
        arrow_doc = load(LT / "artifact/showcase/ssg_8000_arrows_artifact.json")
        if not isinstance(arrow_doc, dict) or len(arrow_doc.get("pools", [])) != 1 or arrow_doc["pools"][0].get("rolls") != 1:
            fail("ssg_8000_artifact: artifact arrow helper table missing or invalid")
        lore = lore_of(bow)
        if not lore or len(lore) < 2 or lore[-1].get("text") != CAT_LABEL["artifact"] or lore[-2].get("text") != RARE_LABEL["artifact"]:
            fail("ssg_8000_artifact: bow is missing artifact stamp")
    # Compatibility artifact helper: 24 equal entries = 22 direct items + 2 bundle refs.
    art = docs.get("compat/artifact")
    if art:
        pools = art.get("pools", [])
        if len(pools) != 1 or pools[0].get("rolls") != 1:
            fail("compat artifact.json: must be one rolls-1 pool")
        else:
            es = pools[0].get("entries", [])
            if len(es) != 24 or any(e.get("weight") != 1 for e in es):
                fail("compat artifact.json: expected 24 equal-weight artifact entries")
            refs = [e for e in es if e.get("type") == "minecraft:loot_table"]
            if any(e.get("type") == "minecraft:group" for e in es):
                fail("compat artifact.json: group bundles do not emit both stacks at runtime")
            if len(refs) != 2 or {e.get("value") for e in refs} != {B + "c4_artifact", B + "ssg_8000_artifact"}:
                fail("compat artifact.json: expected the two two-pool bundle references")
            if sum(1 for e in es if e.get("type") == "minecraft:item") != 22:
                fail("compat artifact.json: expected 22 direct item entries plus two bundle refs")
            for e in es:
                if e.get("type") not in ("minecraft:item", "minecraft:loot_table"):
                    fail("compat artifact.json: unexpected artifact entry type " + repr(e.get("type")))
            for where, leaf in iter_items(pools[0], "compat/artifact"):
                lore = lore_of(leaf)
                if not lore or len(lore) < 2 or (lore[-1].get("text") != CAT_LABEL["artifact"] or lore[-2].get("text") != RARE_LABEL["artifact"]):
                    fail("compat artifact.json: wrong artifact stamp at " + where)
    # Care package artifact: 34 equal entries = 32 direct items + 2 bundle refs, no lamp.
    ca = docs.get("offer/carepackage/artifact")
    if ca:
        pools = ca.get("pools", [])
        if len(pools) != 1 or pools[0].get("rolls") != 1:
            fail("offer/carepackage/artifact: must be one rolls-1 pool")
        else:
            es = pools[0].get("entries", [])
            if len(es) != 34 or any(e.get("weight") != 1 for e in es):
                fail("offer/carepackage/artifact: expected 34 equal-weight entries")
            if node_lamp_count(pools[0]) != 0:
                fail("offer/carepackage/artifact: must not include the Aladdin lamp")
            refs = [e for e in es if e.get("type") == "minecraft:loot_table"]
            if any(e.get("type") == "minecraft:group" for e in es):
                fail("offer/carepackage/artifact: group bundles do not emit both stacks at runtime")
            if len(refs) != 2 or {e.get("value") for e in refs} != {B + "c4_artifact", B + "ssg_8000_artifact"}:
                fail("offer/carepackage/artifact: expected the two two-pool bundle references")
            if sum(1 for e in es if e.get("type") == "minecraft:item") != 32:
                fail("offer/carepackage/artifact: expected 32 direct items and two two-pool bundle refs among 34 entries")
            STATS["care_artifact_entries"] = len(es)
    # Lamp compatibility helper and the lamp's full new-consumable contract.
    lampdoc = docs.get("compat/lamp")
    if lampdoc:
        pools = lampdoc.get("pools", [])
        if len(pools) != 1 or pools[0].get("rolls") != 1 or len(pools[0].get("entries", [])) != 1:
            fail("artifact/lamp.json: must be one rolls-1 pool with exactly one entry")
        else:
            e = pools[0]["entries"][0]
            c = comps_of(e)
            if e.get("weight") != 1 or item_base_name(e) != "paper":
                fail("artifact/lamp.json: lamp must use inert paper base (not BlockItem) with weight 1")
            expected_c = {
                "minecraft:item_name": {"text": "阿拉丁神灯 | Aladdin's Lamp", "color": "#FFD700", "bold": True, "italic": False},
                "minecraft:custom_data": {"rims_lamp": True},
                "minecraft:max_stack_size": 1,
                "minecraft:consumable": {"consume_seconds": 0.05, "animation": "none", "has_consume_particles": False, "sound": "minecraft:block.beacon.activate"},
                "minecraft:use_cooldown": {"seconds": 1.0, "cooldown_group": "pubb:lamp"},
                "minecraft:enchantment_glint_override": True,
                "minecraft:item_model": "minecraft:yellow_shulker_box",
            }
            for k, v in expected_c.items():
                if c.get(k) != v:
                    fail("artifact/lamp.json: lamp component " + k + " differs from locked contract: " + repr(c.get(k)))
            lore = c.get("minecraft:lore", [])
            if len(lore) < 4 or lore[-2].get("text") != RARE_LABEL["legacy"] or lore[-1].get("text") != CAT_LABEL["tool"]:
                fail("artifact/lamp.json: lamp custom lore plus legacy/tool stamps are missing")
            # The base plus item_model must reproduce the original look without
            # adding any block-placing, container or direct-consumption bypass.
            if set(c) != set(expected_c) | {"minecraft:lore"}:
                fail("artifact/lamp.json: unexpected lamp components: " + repr(sorted(set(c) - set(expected_c) - {"minecraft:lore"})))
    # ---- Carepackage: native artifact, supply-set, and metal pools. ----
    tier = docs.get("tier/carepackage")
    rockets_doc = docs.get("offer/carepackage/rockets")
    rocket_total_p = None
    rocket_table_probs = None
    supply_count = 0
    inclusion = defaultdict(int)
    if tier:
        pools = tier.get("pools", [])
        if len(pools) != 3:
            fail("tier/carepackage: expected three native pools (artifact, supplies, metal)")
        else:
            p_art, p_sup, p_metal = pools
            want_art = {"type": "minecraft:loot_table", "value": "pubb:offer/carepackage/artifact", "weight": 1}
            want_sup = {"type": "minecraft:loot_table", "value": "pubb:offer/carepackage/supplies", "weight": 1}
            want_metal = {"type": "minecraft:loot_table", "value": "pubb:offer/carepackage/metal", "weight": 1}
            es_art = p_art.get("entries", [])
            if p_art.get("rolls") != 1 or es_art != [want_art]:
                fail("tier/carepackage: first pool must be exactly one rolls-1 artifact ref; got " + repr(p_art))
            if p_sup.get("rolls") != 1 or p_sup.get("entries", []) != [want_sup]:
                fail("tier/carepackage: second pool must be exactly one rolls-1 supplies ref; got " + repr(p_sup))
            if p_metal.get("rolls") != 1 or p_metal.get("entries", []) != [want_metal]:
                fail("tier/carepackage: third pool must be exactly one rolls-1 metal ref; got " + repr(p_metal))
            # Exactly one artifact path must exist.  The supplies subtree must
            # contain neither artifact-stamped leaves nor artifact helper refs.
            art_refs = [r for r in walk_refs(tier) if r == "pubb:offer/carepackage/artifact"]
            if art_refs != ["pubb:offer/carepackage/artifact"]:
                fail("tier/carepackage: expected exactly one artifact-pool reference, got " + str(len(art_refs)))
            STATS["care_tier_artifact_refs"] = len(art_refs)
            supply_artifact_leaves = []
            for where, e in iter_reachable_items(docs, "offer/carepackage/supplies"):
                lore = lore_of(e)
                if len(lore) >= 2 and lore[-2].get("text") == RARE_LABEL["artifact"] and lore[-1].get("text") == CAT_LABEL["artifact"]:
                    supply_artifact_leaves.append(where + " " + item_base_name(e))
            supply_artifact_refs = [r for r in walk_refs({"type": "minecraft:generic", "pools": [p_sup]})
                                    if r == "pubb:offer/carepackage/artifact" or r.startswith("pubb:artifact/")]
            if supply_artifact_leaves or supply_artifact_refs:
                fail("tier/carepackage: supplies reach another artifact path: " + repr((supply_artifact_leaves[:8], sorted(set(supply_artifact_refs)))))
            STATS["care_tier_reachable_artifact_leaves"] = len(supply_artifact_leaves)
            # One supplies roll selects one of C(9,5)=126 real five-category tables.
            sup = docs.get("offer/carepackage/supplies")
            if sup:
                spools = sup.get("pools", [])
                if len(spools) != 1 or spools[0].get("rolls") != 1:
                    fail("offer/carepackage/supplies: must be one rolls-1 pool")
                else:
                    es = spools[0].get("entries", [])
                    supply_count = len(es)
                    if len(es) != 126:
                        fail("offer/carepackage/supplies: expected 126 equal-weight five-category refs, got " + str(len(es)))
                    expected_refs = {CARE_CATEGORY_SET_DIR + "_".join(s): s for s in CARE_CATEGORY_SETS}
                    seen = []
                    for ei, ref in enumerate(es):
                        val = ref.get("value")
                        if (ref.get("type") != "minecraft:loot_table" or ref.get("weight") != 1
                                or val not in expected_refs):
                            fail("offer/carepackage/supplies: entry " + str(ei) + " is not an equal-weight ref to a locked category set: " + repr(ref))
                            continue
                        category_set = expected_refs[val]
                        seen.append(category_set)
                        tdkey = "offer/carepackage/category_sets/" + "_".join(category_set)
                        td = docs.get(tdkey)
                        if not isinstance(td, dict) or td.get("type") != "minecraft:generic":
                            fail(tdkey + ": missing real generic category-set table")
                            continue
                        tpools = td.get("pools", [])
                        if len(tpools) != 5:
                            fail(tdkey + ": must have exactly five real category pools, got " + str(len(tpools)))
                            continue
                        for pi, cat in enumerate(category_set):
                            want_pool = {"rolls": 1, "entries": [
                                {"type": "minecraft:loot_table", "value": CARE_BULK_DIR + cat, "weight": 1}]}
                            if tpools[pi] != want_pool:
                                fail(tdkey + ": pool " + str(pi) + " must select exactly bulk/" + cat + "; got " + repr(tpools[pi]))
                    want_sets = set(CARE_CATEGORY_SETS)
                    if len(seen) != 126 or len(set(seen)) != 126 or set(seen) != want_sets:
                        fail("offer/carepackage/supplies: refs do not cover each of the 126 five-category sets exactly once")
                    for selected in seen:
                        for c in selected:
                            inclusion[c] += 1
                    bad_inclusion = {c: inclusion[c] for c in ALL_CATEGORIES if inclusion[c] != 70}
                    if bad_inclusion:
                        fail("offer/carepackage/supplies: every category must appear in 70/126 sets; got " + repr(dict(inclusion)))
                    STATS["care_supply_category_set_tables"] = len(es)
                    STATS["care_supply_category_inclusion_percent"] = {c: round(100.0 * inclusion[c] / 126.0, 6) for c in ALL_CATEGORIES}
                    # Every non-material bulk table emits two one-stack slots.
                    # Weapon has one rocket-capable 3:2 slot and one core-only
                    # slot, so a real airdrop can contain at most one rocket
                    # launcher.  Material uses its separate 8-roll pool.
                    bulk_valid = 0
                    wb_want = [
                        {"type": "minecraft:loot_table", "value": "pubb:offer/carepackage/rockets", "weight": 3},
                        {"type": "minecraft:loot_table", "value": "pubb:offer/carepackage/weapon_core", "weight": 2},
                    ]
                    wb_want_pools = [
                        {"rolls": 1, "entries": wb_want},
                        {"rolls": 1, "entries": [
                            {"type": "minecraft:loot_table", "value": "pubb:offer/carepackage/weapon_core", "weight": 1},
                        ]},
                    ]
                    for cat in ALL_CATEGORIES:
                        bkey = "offer/carepackage/bulk/" + cat
                        bd = docs.get(bkey)
                        bp = bd.get("pools", []) if isinstance(bd, dict) else []
                        if cat == "weapon":
                            ok = isinstance(bd, dict) and bp == wb_want_pools
                            if not ok:
                                fail(bkey + ": must be two rolls-1 pools (rockets:core 3:2, then core-only); got " + repr(bp))
                            else:
                                for pool in bp:
                                    for e in pool.get("entries", []):
                                        if Fraction(e.get("weight", 1)) <= 0:
                                            fail(bkey + ": weapon bulk entry has non-positive weight")
                                            ok = False
                                        if _entry_worst_slots(e, docs, {}, frozenset()) != 1:
                                            fail(bkey + ": each weapon bulk slot must occupy exactly one stack; offender " + repr(item_base_name(e)))
                                            ok = False
                                if ok:
                                    bulk_valid += 1
                            continue
                        ok = isinstance(bd, dict) and len(bp) == 1
                        if not ok:
                            fail(bkey + ": must be a real table with one pool")
                            continue
                        bes = bp[0].get("entries", [])
                        if not bes:
                            fail(bkey + ": bulk entries must be nonempty")
                            ok = False
                        if cat == "material":
                            if bp[0].get("rolls") != CARE_MATERIAL_ROLLS:
                                fail(bkey + ": material bulk must use 8 rolls (legendary weights, airdrop roll cap)")
                                ok = False
                            if len(bes) != 33 or sum(1 for e in bes if e.get("type") == "minecraft:empty") != 1:
                                fail(bkey + ": material bulk must be 16 normal + 16 iridescent direct items + one empty")
                                ok = False
                            if any(e.get("type") not in ("minecraft:item", "minecraft:empty") for e in bes):
                                fail(bkey + ": material bulk must not use nested references or groups")
                                ok = False
                            for e in bes:
                                if Fraction(e.get("weight", 1)) <= 0:
                                    fail(bkey + ": material bulk entry has non-positive weight")
                                    ok = False
                            if ok:
                                bulk_valid += 1
                            continue
                        if bp[0].get("rolls") != {"type": "minecraft:uniform", "min": 2, "max": 2}:
                            fail(bkey + ": bulk rolls must be uniform 2..2; got " + repr(bp[0].get("rolls")))
                            ok = False
                        for e in bes:
                            if Fraction(e.get("weight", 1)) <= 0:
                                fail(bkey + ": bulk entry has non-positive weight")
                                ok = False
                            if _entry_worst_slots(e, docs, {}, frozenset()) != 1:
                                fail(bkey + ": every bulk roll must occupy exactly one stack; offender " + repr(item_base_name(e)))
                                ok = False
                        if any(e.get("type") != "minecraft:item" for e in bes):
                            fail(bkey + ": every non-weapon, non-material bulk entry must be a direct stack-producing item")
                            ok = False
                        if ok:
                            bulk_valid += 1
                    STATS["care_bulk_tables"] = bulk_valid
                    if bulk_valid == len(ALL_CATEGORIES):
                        # Supplies pick five distinct categories. Material emits
                        # up to 8 stacks; every other category emits 2 stacks.
                        # Take the max/min over all real five-category sets.
                        cat_max = {c: CARE_BULK_ROLLS[1] for c in ALL_CATEGORIES}
                        cat_max["material"] = CARE_MATERIAL_ROLLS
                        cat_min = {c: CARE_BULK_ROLLS[0] for c in ALL_CATEGORIES}
                        cat_min["material"] = 0
                        STATS["care_supply_min_stacks"] = min(sum(cat_min[c] for c in cs) for cs in CARE_CATEGORY_SETS)
                        STATS["care_supply_max_stacks"] = max(sum(cat_max[c] for c in cs) for cs in CARE_CATEGORY_SETS)
                        STATS["care_artifact_max_stacks"] = _file_worst_slots("offer/carepackage/artifact", docs, {})
                        STATS["care_total_min_stacks"] = 1 + 1 + STATS["care_supply_min_stacks"]
                        STATS["care_total_max_stacks"] = STATS["care_artifact_max_stacks"] + 1 + STATS["care_supply_max_stacks"]
                        if STATS["care_artifact_max_stacks"] != 2:
                            fail("carepackage: single artifact roll must physically occupy at most two stacks, got " + str(STATS["care_artifact_max_stacks"]))
    # Weapon has two rolls-1 slots: only the first can draw the rocket family
    # at 3:2, and the second is core-only.  Weapon appears in 5/9 of selected
    # category sets, so each airdrop has P=1/3 of one rocket, each rocket has
    # P=1/24, and no airdrop can contain two rocket-family stacks.
    if "offer/carepackage/weapon" in docs:
        fail("offer/carepackage/weapon: retired single-child wrapper must not exist; use bulk/weapon")
    weapon_bulk = docs.get("offer/carepackage/bulk/weapon")
    weapon_bulk_probs = None
    if weapon_bulk:
        wbpools = weapon_bulk.get("pools", [])
        want_w = [
            {"type": "minecraft:loot_table", "value": "pubb:offer/carepackage/rockets", "weight": 3},
            {"type": "minecraft:loot_table", "value": "pubb:offer/carepackage/weapon_core", "weight": 2},
        ]
        want_core = [
            {"type": "minecraft:loot_table", "value": "pubb:offer/carepackage/weapon_core", "weight": 1},
        ]
        if (len(wbpools) != 2 or
                wbpools[0].get("rolls") != 1 or
                wbpools[1].get("rolls") != 1 or
                wbpools[0].get("entries", []) != want_w or
                wbpools[1].get("entries", []) != want_core):
            fail("offer/carepackage/bulk/weapon: must be two rolls-1 pools (rockets:core 3:2, then core-only); got " + repr(wbpools))
        else:
            weapon_bulk_probs = condition_probs(want_w)
            if weapon_bulk_probs != [Fraction(3, 5), Fraction(2, 5)]:
                fail("offer/carepackage/bulk/weapon: conditional probabilities must be 60% rockets / 40% core")
            if _file_worst_slots("offer/carepackage/bulk/weapon", docs, {}) != 2:
                fail("offer/carepackage/bulk/weapon: two rolls-1 slots must yield exactly two weapon stacks")
            STATS["rocket_max_per_box"] = 1
    if weapon_bulk_probs is not None and supply_count == 126:
        weapon_p = Fraction(inclusion["weapon"], supply_count)
        if weapon_p != Fraction(5, 9):
            fail("carepackage: weapon category inclusion must be exactly 5/9")
        rocket_total_p = weapon_bulk_probs[0] * weapon_p
        if rocket_total_p != Fraction(1, 3):
            fail("carepackage: per-box rocket probability must be exactly 1/3; got " + str(rocket_total_p))
    if rockets_doc:
        rpools = rockets_doc.get("pools", [])
        if len(rpools) != 1 or rpools[0].get("rolls") != 1:
            fail("offer/carepackage/rockets: must be one rolls-1 pool")
        else:
            res = rpools[0].get("entries", [])
            if len(res) != 8 or any(e.get("weight") != 1 for e in res):
                fail("offer/carepackage/rockets: expected eight equal-weight rocket items")
            names = [item_base_name(e) for e in res if e.get("type") == "minecraft:item"]
            if names != ["crossbow"] * 8:
                fail("offer/carepackage/rockets: all eight custom rocket launchers must use the crossbow base item: " + repr(names))
            # Rocket identity lives in custom_data.id; the visible base item is crossbow
            # for every one of the eight (names are not unique).  Lock the ids/order hard.
            want_ids = ["rims:firework_crossbow"] + ["rims:rocket_" + n.split("ext_rocket_", 1)[1] for n in ROCKETS[1:]]
            ids = []
            for e in res:
                cd = comps_of(e).get("minecraft:custom_data", comps_of(e).get("custom_data", {}))
                ids.append(cd.get("id"))
            if ids != want_ids:
                fail("offer/carepackage/rockets: rocket custom_data ids/order differ from locked list: " + repr(ids))
            if len(res) == 8:
                rweight_total = sum(x.get("weight", 1) for x in res)
                rocket_table_probs = [Fraction(e.get("weight", 1), rweight_total) for e in res]
                if any(p != Fraction(1, 8) for p in rocket_table_probs):
                    fail("offer/carepackage/rockets: every entry must be 1/8 conditional")
            if _file_worst_slots("offer/carepackage/rockets", docs, {}) != 1:
                fail("offer/carepackage/rockets: one roll must produce exactly one weapon stack")
    if rocket_total_p is not None and rocket_table_probs is not None:
        rocket_each_p = rocket_total_p * rocket_table_probs[0]
        if rocket_each_p != Fraction(1, 24):
            fail("carepackage: each rocket must be 1/24 per box; got " + str(rocket_each_p))
        STATS["rocket_per_box_percent"] = float(rocket_total_p * 100)
        STATS["rocket_each_per_box_percent"] = float(rocket_each_p * 100)
        STATS["rocket_conditional_on_weapon_percent"] = 60.0
        STATS["rocket_box_event_count_formula"] = "weapon selected with p=5/9; one rocket-capable rolls-1 slot at 3/5; X in {0,1}; P(X=1)=E[X]=1/3"

def check_food(docs):
    for tkey in GENERATED_TIERS:
        care = tkey == "carepackage"
        tier = "legendary" if care else tkey
        weights = FOOD_WEIGHTS[tier]
        totalw = sum(weights)
        # Offer routing and group probabilities.
        offer_key = "offer/" + tkey + "/food"
        obj = docs.get(offer_key)
        if not obj:
            continue
        pools = obj.get("pools", [])
        if len(pools) != 1 or pools[0].get("rolls") != 1:
            fail(offer_key + ": food offer must be one rolls-1 pool")
            continue
        want = {}
        for gi, bases in enumerate(FOOD_GROUPS.values()):
            if weights[gi] == 0:
                continue
            each = Fraction(weights[gi], totalw * len(bases))
            for base in bases:
                if base == "cake":
                    want["minecraft:cake"] = each * Fraction(85, 100)
                else:
                    want["pubb:tint/food/" + tkey + "/" + base] = each * Fraction(85, 100)
        want["empty"] = Fraction(15, 100)
        es = pools[0].get("entries", [])
        probs = condition_probs(es)
        got = {}
        for e, p in zip(es, probs):
            if e.get("type") == "minecraft:empty":
                got["empty"] = p
            elif e.get("type") == "minecraft:loot_table":
                got[e.get("value")] = p
            else:
                got[e.get("name")] = p
                if item_base_name(e) == "cake" and not count_equal(e, 1):
                    fail(offer_key + ": cake entry count must be fixed at 1")
                lore = lore_of(e)
                if care:
                    if len(lore) < 2 or lore[-2].get("text") != RARE_LABEL["legendary"]:
                        fail(offer_key + ": carepackage plain cake must carry the legendary stamp")
                elif len(lore) >= 2 and lore[-2].get("text") in RARE_LABEL.values():
                    fail(offer_key + ": ordinary cake must not carry a rarity stamp")
        if got != want:
            fail(offer_key + ": food grouping weights differ from locked " + tier + " groups")
        if sum(probs) != 1:
            fail(offer_key + ": probabilities do not sum to 1")
        # Tint families: 90% ordinary / 10% iridescent, count and roll contracts.
        for base in FOOD_TINT_BASES:
            key = "tint/food/" + tkey + "/" + base
            tobj = docs.get(key)
            if not tobj:
                continue
            tpools = tobj.get("pools", [])
            if len(tpools) != 1:
                fail(key + ": tint must have one pool")
                continue
            pool = tpools[0]
            count = food_count(tier, base, care)
            expect_rolls = {"type": "minecraft:uniform", "min": 1, "max": 2} if base in FOOD_NONSTACK else 1
            if pool.get("rolls") != expect_rolls:
                fail(key + ": serving rolls should be " + repr(expect_rolls) + ", got " + repr(pool.get("rolls")))
            es = [e for _, e in iter_reachable_items(docs, key)]
            suspicious = base == "suspicious_stew"
            wc = defaultdict(int)
            effect_weights = defaultdict(Fraction)
            allowed_effects = dict(STEW_EFFECTS)
            want_count = (1 if base in FOOD_NONSTACK or count == 1 else
                          {"type": "minecraft:uniform", "min": 1, "max": count})
            for e in es:
                if e.get("type") != "minecraft:item":
                    fail(key + ": tint entry is not a direct item")
                    continue
                if item_base_name(e) != base:
                    fail(key + ": tint entry item name " + repr(e.get("name")) + " does not match family " + base)
                if count_of(e) != want_count:
                    fail(key + ": item stack count must be " + repr(want_count) + ", got " + repr(count_of(e)))
                wc[e.get("weight")] += 1
                c = comps_of(e)
                if suspicious:
                    eff = c.get("minecraft:suspicious_stew_effects")
                    if not isinstance(eff, list) or len(eff) != 1:
                        fail(key + ": suspicious stew must carry exactly one effect")
                        continue
                    itemfx = eff[0]
                    eid = itemfx.get("id", "")
                    ename = short(eid)
                    if ename not in allowed_effects or not eid.startswith("minecraft:"):
                        fail(key + ": unknown suspicious stew effect " + repr(eid))
                        continue
                    if itemfx.get("duration") != allowed_effects[ename]:
                        fail(key + ": wrong duration for suspicious effect " + ename)
                    effect_weights[ename] += Fraction(e.get("weight", 0))
                else:
                    if "minecraft:suspicious_stew_effects" in c:
                        fail(key + ": only suspicious_stew may carry stew effects")
                lore = lore_of(e)
                components = comps_of(e)
                flame_kelp = (
                    tkey == "rare" and base == "dried_kelp"
                    and components.get("minecraft:enchantments") == {"minecraft:fire_aspect": 1}
                )
                if flame_kelp:
                    item_name = components.get("minecraft:item_name")
                    if (item_name != {"bold": True, "italic": False, "text": "DriedKelp"}
                            or count_of(e) != {"type": "minecraft:uniform", "min": 1, "max": 3}):
                        fail(key + ": legacy fire-aspect dried kelp must retain its name and count 1..3")
                    STATS["fire_aspect_dried_kelp"] = True
                if lore:
                    if (e.get("weight") == 1 and not flame_kelp
                            and (len(lore) < 2 or lore[-2].get("text") != RARE_LABEL["iridescent"])):
                        fail(key + ": weight-1 tint entry is not iridescent-stamped")
                    if e.get("weight") == 1 and not flame_kelp and components.get("minecraft:enchantment_glint_override") is not True:
                        fail(key + ": iridescent food is missing enchantment_glint_override=true")
                    if e.get("weight") != 1 and components.get("minecraft:enchantment_glint_override") is True:
                        fail(key + ": ordinary food must stay visually plain (unexpected glint override)")
                    if e.get("weight") != 1:
                        if care:
                            if len(lore) < 2 or lore[-2].get("text") != RARE_LABEL["legendary"]:
                                fail(key + ": carepackage ordinary tint entry must carry the legendary stamp")
                        elif len(lore) >= 2 and lore[-2].get("text") in RARE_LABEL.values():
                            fail(key + ": ordinary tint entry unexpectedly carries a rarity stamp")
            if suspicious:
                # Ten effects x (ordinary clone weight 27 + three state clones weight 1) = 300.
                if wc != {27: 10, 1: 30} or len(es) != 40:
                    fail(key + ": suspicious stew weight/entry multiplicity is not 10x27 ordinary + 30x1 iridescent clones")
                if set(effect_weights) != set(allowed_effects):
                    fail(key + ": suspicious stew is missing one or more locked effects")
                for ef, w in effect_weights.items():
                    if w != Fraction(30, 1):
                        fail(key + ": suspicious effect " + ef + " has non-uniform weight " + str(w))
                if sum(effect_weights.values()) != 300:
                    fail(key + ": suspicious stew total weight is not 300")
            else:
                expected_weights = [(1, 4), (27, 1)] if (
                    tkey == "rare" and base == "dried_kelp"
                ) else [(1, 3), (27, 1)]
                expected_entries = 5 if tkey == "rare" and base == "dried_kelp" else 4
                if sorted(wc.items()) != expected_weights or len(es) != expected_entries:
                    fail(key + ": tint entries do not match ordinary, iridescent and legacy flame-kelp weights")


def check_ammo(docs):
    for tier in TIERS:
        key = "offer/" + tier + "/ammo"
        obj = docs.get(key)
        if not obj:
            continue
        pools = obj.get("pools", [])
        if len(pools) != 1 or pools[0].get("rolls") != 1:
            fail(key + ": ammo must be one rolls-1 pool")
            continue
        es = pools[0].get("entries", [])
        probs = condition_probs(es)
        n_arrows_expected = len(ARROW_COUNTS[tier]) + 1 + len(TIPPED_ARROWS[tier])
        arrow_count = 0
        plain = []
        tipped = []
        spectral = 0
        fire = []
        wind = []
        for e, p in zip(es, probs):
            if e.get("type") == "minecraft:empty":
                if p != Fraction(15, 100):
                    fail(key + ": empty outcome must be exactly 15%")
                continue
            if e.get("type") != "minecraft:item":
                fail(key + ": non-item ammo entry")
                continue
            name = item_base_name(e)
            if name in ("arrow", "spectral_arrow", "tipped_arrow"):
                arrow_count += 1
                c = count_of(e)
                if not (isinstance(c, dict) and c.get("type") == "minecraft:uniform"
                        and c.get("min") == 1 and isinstance(c.get("max"), int)
                        and c["max"] % 4 == 0):
                    fail(key + ": arrow stack count must be uniform 1..a multiple of 4")
                    continue
                if name == "arrow":
                    plain.append(c["max"])
                    pc = None
                elif name == "spectral_arrow":
                    spectral += 1
                    if c["max"] != 8:
                        fail(key + ": spectral_arrow count must be uniform 1..8")
                    pc = None
                else:
                    pc = comps_of(e).get("minecraft:potion_contents")
                    if not isinstance(pc, dict) or not pc.get("potion", "").startswith("minecraft:"):
                        fail(key + ": tipped arrow lacks its potion_contents effect")
                        continue
                    tipped.append((short(pc["potion"]), c["max"]))
                if p != Fraction(85, 100) / 3 / n_arrows_expected:
                    fail(key + ": arrow entry " + name + " has wrong conditional probability " + str(p))
            elif name == "firework_rocket":
                fire.append(e)
                c = comps_of(e)
                if count_of(e) != {"type": "minecraft:uniform", "min": 1, "max": 8}:
                    fail(key + ": firework_rocket count must be uniform 1..8")
                if c.get("minecraft:fireworks") != FIREWORK_COMPONENT["minecraft:fireworks"]:
                    fail(key + ": firework_rocket lost its locked fireworks component")
                if p != Fraction(85, 100) / 3:
                    fail(key + ": firework_rocket must be 85%/3 of the ammo offer")
            elif name == "wind_charge":
                wind.append(e)
                if count_of(e) != {"type": "minecraft:uniform", "min": 1, "max": 4}:
                    fail(key + ": wind_charge count must be uniform 1..4")
                if p != Fraction(85, 100) / 3:
                    fail(key + ": wind_charge must be 85%/3 of the ammo offer")
            else:
                fail(key + ": unexpected ammo item " + repr(name))
        if arrow_count != n_arrows_expected:
            fail(key + ": arrow entry count " + str(arrow_count) + " should be " + str(n_arrows_expected))
        if sorted(plain) != sorted(ARROW_COUNTS[tier]):
            fail(key + ": plain arrow counts differ: " + repr(plain))
        if spectral != 1:
            fail(key + ": expected exactly one spectral_arrow entry")
        if sorted(tipped) != sorted(TIPPED_ARROWS[tier]):
            fail(key + ": tipped arrow effect/count set differs from locked list")
        if len(fire) != 1 or len(wind) != 1:
            fail(key + ": expected exactly one firework_rocket and one wind_charge entry")


def check_potions(docs):
    for tier in TIERS:
        key = "offer/" + tier + "/potion"
        obj = docs.get(key)
        if not obj:
            continue
        pools = obj.get("pools", [])
        if len(pools) != 2:
            fail(key + ": potion offer must have two independent pools")
            continue
        p1, p2 = pools
        if p1.get("rolls") != 1 or p2.get("rolls") != 1:
            fail(key + ": both potion pools must roll exactly once")
        es = p1.get("entries", [])
        if len(es) != 42:
            fail(key + ": first potion pool must have 41 potion entries plus one empty, got " + str(len(es)))
        probs = condition_probs(es) if es else []
        if (sum(p for e, p in zip(es, probs) if e.get("type") == "minecraft:empty") != Fraction(15, 100)
                or any(p != Fraction(85, 100) / 41 for e, p in zip(es, probs)
                       if e.get("type") != "minecraft:empty")
                or sum(probs) != 1):
            fail(key + ": first potion pool must allocate 15% to empty and 85% evenly across 41 potions")
        splash_seen = []
        lingering_seen = []
        for e in es:
            if e.get("type") == "minecraft:empty":
                continue
            if e.get("type") != "minecraft:item":
                fail(key + ": non-item potion entry")
                continue
            name = item_base_name(e)
            c = comps_of(e)
            pc = c.get("minecraft:potion_contents", {})
            if name == "lingering_potion":
                if not isinstance(pc, dict) or not pc.get("potion", "").startswith("minecraft:"):
                    fail(key + ": lingering potion lacks potion_contents.potion")
                    continue
                lingering_seen.append(short(pc["potion"]))
            elif name == "splash_potion":
                if isinstance(pc, dict) and pc.get("potion", "").startswith("minecraft:") and set(pc) == {"potion"}:
                    splash_seen.append(short(pc["potion"]))
                else:
                    fail(key + ": splash potion must be a plain vanilla potion without custom effects")
            else:
                fail(key + ": unexpected potion item " + repr(name))
        if sorted(splash_seen) != sorted(SPLASH_POTIONS):
            fail(key + ": splash potion effect list differs from locked 34")
        if sorted(lingering_seen) != sorted(LINGERING_POTIONS):
            fail(key + ": lingering potion effect list differs from locked 7")
        # Second pool: 20% empty / 80% experience bottle, XP count scales by rarity.
        es2 = p2.get("entries", [])
        if len(es2) != 3:
            fail(key + ": experience pool must have its original empty, added 15% empty, and experience bottle")
            continue
        empty = [e for e in es2 if e.get("type") == "minecraft:empty"]
        xp = [e for e in es2 if e.get("type") == "minecraft:item"]
        if len(empty) != 2 or len(xp) != 1 or item_base_name(xp[0]) != "experience_bottle":
            fail(key + ": experience pool must contain two empty outcomes and one experience_bottle")
            continue
        pp = condition_probs(es2)
        empty_probs = [p for e, p in zip(es2, pp) if e.get("type") == "minecraft:empty"]
        empty_p = sum(empty_probs)
        xp_p = sum(p for e, p in zip(es2, pp) if e.get("type") == "minecraft:item")
        if (sorted(empty_probs) != [Fraction(15, 100), Fraction(17, 100)]
                or empty_p != Fraction(32, 100) or xp_p != Fraction(68, 100)):
            fail(key + ": potion secondary pool empties must be 15% added plus 17% original, leaving 68% XP")
        want_xp = {"type": "minecraft:uniform", "min": 1, "max": XP_POTION_COUNTS[tier]}
        if count_of(xp[0]) != want_xp:
            fail(key + ": XP bottle count should be uniform 1.." + str(XP_POTION_COUNTS[tier]) + ", got " + repr(count_of(xp[0])))


# ---------------------------------------------------------------------------
# Capacity: hard per-leaf stack bounds, SOFT worst-case box-slot observation.
# ---------------------------------------------------------------------------
TOOL_SUFFIXES = ("_sword", "_pickaxe", "_axe", "_shovel", "_hoe", "_spear", "_helmet", "_chestplate", "_leggings", "_boots")
ONE_STACK_NAMES = {
    "bow", "crossbow", "shield", "trident", "mace", "shears", "fishing_rod", "flint_and_steel",
    "elytra", "totem_of_undying", "spyglass", "brush", "carrot_on_a_stick", "warped_fungus_on_a_stick",
    "potion", "splash_potion", "lingering_potion", "bundle", "milk_bucket", "water_bucket", "lava_bucket",
    "cod_bucket", "salmon_bucket", "axolotl_bucket", "tadpole_bucket", "pufferfish_bucket",
    "tropical_fish_bucket", "powder_snow_bucket", "cake", "music_disc_5", "music_disc_pigstep",
}
ONE_STACK_NAMES -= {"cake"}


def stack_limit(e):
    c = comps_of(e)
    ms = c.get("minecraft:max_stack_size")
    if type(ms) is int and ms > 0:
        return ms
    name = item_base_name(e)
    if name in FOOD_NONSTACK or name in ONE_STACK_NAMES:
        return 1
    if name.endswith(TOOL_SUFFIXES) or name.endswith("_shulker_box") or name.endswith("_bed"):
        return 1
    if name.endswith("_boat") or name.endswith("_raft"):
        return 1
    if name == "bucket":
        return 16
    if name in ("ender_pearl", "snowball", "egg", "breeze_rod"):
        return 16
    return 64


def check_unstackable_hard_constraints(docs):
    unstackable_leaves = 0
    for key, obj in docs.items():
        for where, e in iter_items(obj, key):
            name = item_base_name(e)
            lim = stack_limit(e)
            n = max_count(e)
            if lim == 1:
                unstackable_leaves += 1
            if name in FOOD_NONSTACK:
                # Each unstackable serving is one rolled stack of count 1.
                if count_of(e) != 1:
                    fail("hard unstackable quantity: " + where + " " + name + " must be one serving per roll, got " + repr(count_of(e)))
            elif lim == 1 and count_of(e) != 1:
                fail("hard unstackable quantity: " + where + " " + name + " must have count 1, got " + repr(count_of(e)))
            if name not in FOOD_NONSTACK and n > lim:
                fail("hard stack overflow inside one reward entry: " + where + " " + name + " count " + str(n) + " exceeds stack limit " + str(lim))
    STATS["stack_limit_one_leaves"] = unstackable_leaves


def _entry_worst_slots(e, docs, memo, visiting, stack_size_cache=None):
    t = e.get("type")
    if t == "minecraft:empty":
        return 0
    if t == "minecraft:item":
        lim = stack_limit(e)
        return (max_count(e) + lim - 1) // lim
    if t == "minecraft:loot_table":
        rid = e.get("value", "")
        key = rid.split(":", 1)[1] if ":" in rid else rid
        if key in visiting:
            return 0
        return _file_worst_slots(key, docs, memo, visiting | {key})
    if t == "minecraft:group" or t == "minecraft:sequence":
        return sum(_entry_worst_slots(c, docs, memo, visiting) for c in e.get("children", []))
    if t == "minecraft:alternatives":
        return max([_entry_worst_slots(c, docs, memo, visiting) for c in e.get("children", [])] or [0])
    return 0


def _file_worst_slots(key, docs, memo, visiting=frozenset()):
    if key in memo:
        return memo[key]
    obj = docs.get(key)
    if not isinstance(obj, dict):
        return 0
    total = 0
    for pool in obj.get("pools", []):
        rolls = pool.get("rolls", 0)
        rmax = rolls.get("max", rolls.get("value", rolls.get("min", 0))) if isinstance(rolls, dict) else rolls
        if not isinstance(rmax, int) or rmax < 0:
            rmax = 0
        worst = 0
        for e in pool.get("entries", []):
            if e.get("weight", 1) <= 0:
                continue
            worst = max(worst, _entry_worst_slots(e, docs, memo, visiting | {key}))
        total += rmax * worst
    memo[key] = total
    return total


def check_capacity_observation(docs):
    # Ordinary bulk loot stays advisory: vanilla discards stacks once all 27
    # slots are occupied.  Carepackage is different: its artifact is now an
    # ordinary pool in the same native draw, so the worst-case total stack count
    # of the COMPLETE draw (artifact + supplies) must not exceed 27.  This is a
    # hard proof obligation, not an observation; LootTable.fill shuffles stacks
    # and discards leftovers, so exceeding 27 could lose the artifact.
    memo = {}
    for tier in GENERATED_TIERS:
        key = "draw/" + tier
        if key not in docs:
            continue
        worst = _file_worst_slots(key, docs, memo)
        STATS.setdefault("draw_worst_slot_upper_bound", {})[tier] = worst
        if tier == "carepackage":
            if worst > ONE_SLOT_LIMIT:
                fail("draw/carepackage: native worst-case upper bound is " + str(worst) + " slots > " + str(ONE_SLOT_LIMIT) + "; vanilla fill may discard the artifact; no placement prefill is allowed")
            STATS["care_capacity_headroom_slots"] = ONE_SLOT_LIMIT - worst
        elif worst > ONE_SLOT_LIMIT:
            warn("capacity observation (SOFT for ordinary bulk, not a failure): draw/" + tier + " worst-case upper bound is " + str(worst) + " slots > " + str(ONE_SLOT_LIMIT) + "-slot box; vanilla may discard ordinary overflow.")


def check_source_leftovers():
    manifest_p = SRC / "manifest.json"
    if manifest_p.is_file():
        try:
            manifest = load(manifest_p)
        except Exception as exc:
            warn("could not read legacy loot_source/pubb/manifest.json: " + str(exc))
            return
        gd = manifest.get("generated_dirs", [])
        if "gift" in gd:
            warn("loot_source/pubb/manifest.json still lists the unused 'gift' output (new generator emits no gift tree)")
        if manifest.get("legacy_ids"):
            warn("loot_source/pubb/manifest.json still lists legacy draw ids " + repr(manifest.get("legacy_ids")) + " (new aliases are under loot_table/, not the old layout)")
    extras = []
    for name in ("gift.json", "tint.json", "upgrade.json"):
        if (SRC / name).exists():
            extras.append(name)
    for name in ("offers", "tiers"):
        if (SRC / name).is_dir():
            extras.append(name + "/")
    if extras:
        warn("loot_source/pubb has unused legacy design files/dirs (not read by checker or new generator): " + ", ".join(extras))
    legacy_offers = SRC / "offers"
    if legacy_offers.is_dir():
        for path in legacy_offers.rglob("*.json"):
            try:
                content = json.dumps(load(path), ensure_ascii=False)
            except Exception as exc:
                fail("invalid unused legacy offer source " + str(path.relative_to(ROOT)) + ": " + str(exc))
                continue
            for forbidden in FORBIDDEN_ENCHANTMENTS:
                if forbidden in content:
                    fail(str(path.relative_to(ROOT)) + ": forbidden enchantment remains in legacy offer snapshot: " + forbidden)


def check_infinite_classification(docs):
    """Classify every live producer, not only the two generated pool references.

    The five direct/bucket runtime refills and the compatibility-give helpers read
    the canonical artifact/infinite stock tables directly.  If labels were applied
    only by build_tactic/build_block, a refilled item would lose its Infinite and
    IRIDESCENT lines.  Assert the canonical leaf tables themselves, their aggregate
    references, every mcfunction loot producer, and every generated infinite leaf.
    The historical artifact/ namespace is not a player-visible category."""
    rlabels = {r.get('english', '') + ' | ' + r.get('chinese', ''): k for k, r in RARE.items()}
    clabels = {c.get('label', c.get('english', '') + ' | ' + c.get('chinese', '')): k for k, c in CATS.items()}
    block_names = {'b' + str(i) for i in range(1, 28)}
    expected = {n: ('block', i) for i, n in enumerate(sorted(block_names, key=lambda n: int(n[1:])), 1)}
    expected.update({'boat': ('boat', None), 'ladder': ('ladder', None),
                     'lava': ('lava', None), 'milk': ('milk', None),
                     'snow': ('snow', None), 'water': ('water', None),
                     'web': ('web', None), 'wind_charge': ('wind', None)})
    base = LT / 'artifact/infinite'
    if not base.is_dir():
        fail('canonical infinite source directory is missing: data/pubb/loot_table/artifact/infinite')
        return
    actual_leaf = set()
    for p in sorted(base.glob('*.json')):
        raw = load(p)
        es = raw.get('pools', [{}])[0].get('entries', [])
        if len(es) == 1 and es[0].get('type') == 'minecraft:item':
            actual_leaf.add(p.stem)
    if actual_leaf != set(expected):
        fail('infinite canonical leaf set changed: missing=' + repr(sorted(set(expected) - actual_leaf))
             + ' extra=' + repr(sorted(actual_leaf - set(expected))))
    infinite = CATS['infinite']
    want_cat_text = infinite.get('label', infinite['english'] + ' | ' + infinite['chinese'])
    want_rare_text = RARE['iridescent']['english'] + ' | ' + RARE['iridescent']['chinese']
    for name, (kind, code) in expected.items():
        p = base / (name + '.json')
        if not p.is_file():
            continue
        raw = load(p)
        es = raw.get('pools', [{}])[0].get('entries', [])
        if len(es) != 1 or es[0].get('type') != 'minecraft:item':
            fail('infinite canonical leaf is not a single item table: ' + p.name)
            continue
        e = es[0]
        comps = comps_of(e)
        cds = [v for k, v in comps.items() if short(k) == 'custom_data']
        if len(cds) != 1 or not isinstance(cds[0], dict):
            fail('infinite canonical leaf lacks one custom_data compound: ' + name)
            continue
        cd = cds[0]
        if cd.get('rims_infinite') != kind:
            fail('infinite canonical marker mismatch for ' + name + ': expected ' + repr(kind) + ', got ' + repr(cd.get('rims_infinite')))
        if code is not None and cd.get('rims_code') != code:
            fail('infinite block code mismatch for ' + name + ': expected ' + str(code) + ', got ' + repr(cd.get('rims_code')))
        lore = lore_of(e)
        if not isinstance(lore, list) or len(lore) < 2:
            fail('infinite canonical leaf has no classification lore: ' + name)
            continue
        last, prev = lore[-1], lore[-2]
        if not isinstance(last, dict) or last.get('text') != want_cat_text:
            fail('infinite canonical leaf final lore is not Infinite for ' + name + ': ' + repr(last))
        elif last.get('color') != CATS['infinite'].get('color', '#AAAAAA') or last.get('bold') is not False or last.get('italic') is not False:
            fail('infinite canonical category style mismatch: ' + name)
        if not isinstance(prev, dict) or prev.get('text') != want_rare_text:
            fail('infinite canonical leaf previous lore is not IRIDESCENT for ' + name + ': ' + repr(prev))
        elif prev.get('color') != RARE['iridescent']['color'] or prev.get('bold') is not True or prev.get('italic') is not False:
            fail('infinite canonical rarity style mismatch: ' + name)
        lore_cats = [x.get('text') for x in lore if isinstance(x, dict) and x.get('text') in clabels]
        lore_rares = [x.get('text') for x in lore if isinstance(x, dict) and x.get('text') in rlabels]
        if lore_cats != [want_cat_text] or lore_rares != [want_rare_text]:
            fail('infinite canonical leaf must have exactly one Infinite + IRIDESCENT stamp: ' + name
                 + ' categories=' + repr(lore_cats) + ' rarities=' + repr(lore_rares))
    STATS['infinite_source_templates'] = len(actual_leaf)

    # The compatibility random helpers are references, not unstamped item leaves.
    aggregates = {}
    for rel in ('artifact/infinite.json', 'artifact/infinite/blocks.json'):
        p = LT / rel
        raw = load(p)
        refs = []
        def gather_refs(x):
            if isinstance(x, dict):
                if x.get('type') == 'minecraft:loot_table':
                    refs.append(x.get('value'))
                for v in x.values():
                    gather_refs(v)
            elif isinstance(x, list):
                for v in x:
                    gather_refs(v)
        gather_refs(raw)
        names = set()
        for ref in refs:
            prefix = 'pubb:artifact/infinite/'
            if not isinstance(ref, str) or not ref.startswith(prefix) or ref[len(prefix):] not in expected:
                fail('infinite aggregate ' + rel + ' references a non-canonical/unclassified table: ' + repr(ref))
            else:
                names.add(ref[len(prefix):])
        if not refs:
            fail('infinite aggregate has no loot references: ' + rel)
        aggregates[rel] = names

    # Walk every tracked runtime/give producer.  Loot refs must hit either a stamped
    # canonical leaf or an aggregate of stamped leaves; the macro's b$(code) covers
    # all 27 stamped block tables.  Also prove that all 35 leaves are reachable.
    loot_ref = re.compile(r'\bloot\s+(pubb:artifact/infinite(?:/[^\s\"\']+)?)')
    covered = set()
    ref_count = 0
    func_files = set()
    for p in sorted((DATA / 'pubb/function').rglob('*.mcfunction')):
        rel = p.relative_to(DATA).as_posix()
        for lineno, line in enumerate(p.read_text(encoding='utf-8').splitlines(), 1):
            if line.lstrip().startswith('#'):
                continue
            for m in loot_ref.finditer(line):
                target = m.group(1)
                ref_count += 1
                func_files.add(rel)
                if target == 'pubb:artifact/infinite':
                    covered.update(aggregates.get('artifact/infinite.json', set()))
                elif target == 'pubb:artifact/infinite/blocks':
                    covered.update(aggregates.get('artifact/infinite/blocks.json', set()))
                elif target == 'pubb:artifact/infinite/b$(code)':
                    covered.update(block_names)
                elif target.startswith('pubb:artifact/infinite/'):
                    name = target[len('pubb:artifact/infinite/'):]
                    if name in expected and name not in block_names and name != 'blocks':
                        covered.add(name)
                    elif name not in expected:
                        fail('mcfunction ' + rel + ':' + str(lineno) + ' uses unclassified/invalid infinite table ' + target)
                    else:
                        covered.add(name)
                else:
                    fail('mcfunction ' + rel + ':' + str(lineno) + ' uses unexpected infinite target ' + target)
    if not ref_count:
        fail('no mcfunction infinite loot producers found; classification audit would be vacuous')
    if covered != set(expected):
        fail('infinite producer coverage is incomplete: missing=' + repr(sorted(set(expected) - covered))
             + ' extra=' + repr(sorted(covered - set(expected))))
    STATS['infinite_producer_function_refs'] = ref_count
    STATS['infinite_producer_functions'] = len(func_files)

    # Generated offers must also stay consistent.  Marker => Infinite + IRIDESCENT;
    # category Infinite => marker; no artifact leaf may carry the infinite marker.
    generated_inf = 0
    for key, obj in docs.items():
        for where, e in iter_items(obj, key):
            comps = comps_of(e)
            cd = next((v for k, v in comps.items() if short(k) == 'custom_data'), {})
            has_inf = isinstance(cd, dict) and 'rims_infinite' in cd
            lore = lore_of(e)
            if not isinstance(lore, list) or not lore or not isinstance(lore[-1], dict):
                continue
            ck = clabels.get(lore[-1].get('text'))
            rk = rlabels.get(lore[-2].get('text')) if len(lore) > 1 and isinstance(lore[-2], dict) else None
            if has_inf:
                generated_inf += 1
                if ck != 'infinite' or rk != 'iridescent':
                    fail('generated infinite item is misclassified at ' + where + ' in ' + key
                         + ': category=' + repr(ck) + ' rarity=' + repr(rk))
                if not isinstance(cd.get('rims_infinite'), str) or not cd.get('rims_infinite'):
                    fail('generated infinite item has an invalid rims_infinite marker at ' + where + ' in ' + key)
            elif ck == 'infinite':
                fail('generated Infinite-category item lacks rims_infinite at ' + where + ' in ' + key)
            if ck == 'artifact' or rk == 'artifact':
                if has_inf:
                    fail('artifact-labelled item carries rims_infinite at ' + where + ' in ' + key)
    if not generated_inf:
        fail('no generated infinite entries found; label audit would be vacuous')
    STATS['infinite_generated_entries'] = generated_inf


# ---------------------------------------------------------------------------
# Runtime independent rebuild. The constants below are a separate
# transcription of the agreed design, NOT an import from build_loot.
# ---------------------------------------------------------------------------
RT_FN = "pubb:loot/runtime"
RT_DIRECT_SLOTS = ([f"hotbar.{i}" for i in range(9)] + [f"inventory.{i}" for i in range(27)]
                   + ["armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand"])
RT_ENCHANT_CLASSES = {
    "helmet": "aqua_affinity binding_curse blast_protection fire_protection projectile_protection protection respiration thorns unbreaking vanishing_curse".split(),
    "chestplate": "binding_curse blast_protection fire_protection projectile_protection protection thorns unbreaking vanishing_curse".split(),
    "leggings": "binding_curse blast_protection fire_protection projectile_protection protection swift_sneak thorns unbreaking vanishing_curse".split(),
    "boots": "binding_curse blast_protection depth_strider feather_falling fire_protection frost_walker projectile_protection protection soul_speed thorns unbreaking vanishing_curse".split(),
    "sword": "fire_aspect knockback sharpness unbreaking vanishing_curse".split(),
    "melee_spear": "fire_aspect knockback lunge sharpness unbreaking vanishing_curse".split(),
    "mace": "breach density fire_aspect unbreaking vanishing_curse wind_burst".split(),
    "trident": "channeling impaling loyalty riptide unbreaking vanishing_curse".split(),
    "bow": "flame infinity power punch unbreaking vanishing_curse".split(),
    "crossbow": "multishot piercing quick_charge unbreaking vanishing_curse".split(),
    "shield": "unbreaking vanishing_curse".split(),
    "axe": "efficiency fortune sharpness silk_touch unbreaking vanishing_curse knockback fire_aspect".split(),
    "pickaxe": "efficiency fortune silk_touch unbreaking vanishing_curse sharpness knockback fire_aspect".split(),
    "shovel": "efficiency fortune silk_touch unbreaking vanishing_curse sharpness knockback fire_aspect".split(),
    "hoe": "efficiency fortune silk_touch unbreaking vanishing_curse sharpness knockback fire_aspect".split(),
    "shears": "efficiency unbreaking vanishing_curse sharpness knockback fire_aspect".split(),
}
RT_LAMP_GRANTS = [
    ("helmet", "iron_helmet", "#minecraft:head_armor", "helmet"),
    ("chestplate", "iron_chestplate", "#minecraft:chest_armor", "chestplate"),
    ("leggings", "iron_leggings", "#minecraft:leg_armor", "leggings"),
    ("boots", "iron_boots", "#minecraft:foot_armor", "boots"),
    ("axe", "iron_axe", "#minecraft:axes", "axe"),
    ("shovel", "iron_shovel", "#minecraft:shovels", "shovel"),
    ("pickaxe", "iron_pickaxe", "#minecraft:pickaxes", "pickaxe"),
    ("sword", "iron_sword", "#pubb:loot_runtime/weapon", "sword"),
]
RT_NON_TACTIC_BASES = ("minecraft:shears", "minecraft:apple", "minecraft:cobblestone",
                       "minecraft:arrow", "minecraft:potion", "minecraft:golden_sword")


def rt_expected_files(docs):
    """Rebuild the deterministic runtime as {repo data-relative path: str or JSON obj}."""
    out = {}

    def put_fn(rel, text):
        out["pubb/function/loot/runtime/" + rel] = text if text.endswith("\n") else text + "\n"

    entity_target = 'data modify storage pubb:loot_rt item_target set value "entity @s"'

    # --- load entry point; no per-tick runtime exists ---
    put_fn("load.mcfunction", "scoreboard objectives add rims_loot_rt dummy")

    # --- the lamp: an event-driven advancement + positive held-item tests ---
    out["pubb/advancement/loot_runtime/consumed_lamp.json"] = {
        "criteria": {"consumed_item": {"trigger": "minecraft:consume_item",
            "conditions": {"item": {"predicates": {"minecraft:custom_data": {"rims_lamp": True}}}}}},
        "rewards": {"function": RT_FN + "/lamp/use"},
    }
    lamp = ["advancement revoke @s only pubb:loot_runtime/consumed_lamp"]
    for table, item, pred, cls in RT_LAMP_GRANTS:
        tests = " ".join("unless items entity @s " + src + " " + pred for src in ("container.*", "armor.*", "weapon.offhand"))
        lamp.append("execute " + tests + " run loot give @s loot pubb:loot_runtime/lamp/iron_" + table)
    lamp += ["scoreboard players set #lamp_has_tactic rims_loot_rt 0",
             "function " + RT_FN + "/lamp/checkheld",
             "execute if score #lamp_has_tactic rims_loot_rt matches 0 run loot give @s loot pubb:offer/legendary/tactic"]
    put_fn("lamp/use.mcfunction", "\n".join(lamp))
    held = []
    for slot in RT_DIRECT_SLOTS:
        held.append("execute if items entity @s " + slot + " *[minecraft:custom_data~{pubb_tactic:1}] run scoreboard players set #lamp_has_tactic rims_loot_rt 1")
    put_fn("lamp/checkheld.mcfunction", "\n".join(held))

    for table, item, pred, cls in RT_LAMP_GRANTS:
        base = {"type": "minecraft:item", "name": "minecraft:" + item,
                "modifier": durability_modifiers()}
        out["pubb/loot_table/loot_runtime/lamp/iron_" + table + ".json"] = {
            "type": "minecraft:generic", "pools": [{
                "rolls": 1,
                "entries": normalize_high_precision_entries(enchantment_variants(base, cls, 1)),
            }],
        }

    # Tactic identity is per-stack provenance, not a base-item-ID list. Many
    # tactics reuse ordinary buckets/boats/dyes, so a base-ID tag would also
    # mistake plain vanilla items for tactics. Every generated tactic entry
    # must carry custom_data.pubb_tactic=1, and no non-tactic offer may contain
    # that marker. Ordinary probes with shared bases must still not be marked.
    def has_tactic_marker(x):
        if isinstance(x, dict):
            if any(short(k) == "pubb_tactic" and v == 1 for k, v in x.items()):
                return True
            return any(has_tactic_marker(v) for v in x.values())
        if isinstance(x, list):
            return any(has_tactic_marker(v) for v in x)
        return False

    marked_bases = set()
    marked_entries = 0
    # care bulk/tactic contains copies of the real legendary tactics. It is a tactic offer too, so its copy of the provenance marker is legitimate (and independently checked below).
    tactic_keys = {"offer/" + tier + "/tactic" for tier in TIERS} | {"offer/carepackage/bulk/tactic"}
    for key, obj in docs.items():
        if key not in tactic_keys and not key.startswith("internal/") and has_tactic_marker(obj):
            fail("runtime check: tactic provenance marker leaked into non-tactic table " + key)
    for key in sorted(tactic_keys):
        obj = docs.get(key)
        entries = [entry for _, entry in iter_reachable_items(docs, key)]
        if not entries:
            fail("runtime check: tactic offer has no item entries: " + key)
        for entry in entries:
            data_parts = []
            for m in mods(entry):
                if mtype(m) != "set_components":
                    continue
                for k, v in (m.get("components") or {}).items():
                    if short(k) == "custom_data":
                        data_parts.append(v)
            if len(data_parts) != 1 or not isinstance(data_parts[0], dict) or data_parts[0].get("pubb_tactic") != 1:
                fail("runtime check: tactic offer entry lacks one unambiguous pubb_tactic marker in " + key + ": " + repr(entry.get("name")))
                continue
            marked_entries += 1
            name = entry.get("name", "")
            marked_bases.add(name if ":" in name else "minecraft:" + name)
    if "minecraft:shears" in marked_bases:
        fail("runtime check: shears are a tool, never a tactic, but carry the tactic marker")
    if "minecraft:shears" not in RT_NON_TACTIC_BASES:
        fail("runtime check: shears must remain in the ordinary-item probes")
    if not marked_bases.isdisjoint(set(RT_NON_TACTIC_BASES)):
        fail("runtime check: ordinary non-tactic base items received the provenance marker: " + repr(sorted(marked_bases & set(RT_NON_TACTIC_BASES))))
    STATS["runtime_tactic_marked_entries"] = marked_entries
    STATS["runtime_tactic_marked_bases"] = len(marked_bases)

    # The weapon tag is cross-derived from the independently verified weapon
    # offers (all normal tiers + carepackage), plus custom golden axe.  Every
    # material of axe is also a weapon and must satisfy the missing-weapon check.
    weapon_names = set()
    def walk_names(x):
        if isinstance(x, dict):
            if x.get("type") == "minecraft:item" and isinstance(x.get("name"), str):
                weapon_names.add(x["name"] if ":" in x["name"] else "minecraft:" + x["name"])
            for v in x.values():
                walk_names(v)
        elif isinstance(x, list):
            for v in x:
                walk_names(v)
    weapon_keys = ["offer/" + tier + "/weapon" for tier in GENERATED_TIERS]
    for key in weapon_keys:
        walk_names(docs.get(key))
    if not weapon_names:
        fail("runtime check: no item names found in the weapon offers to verify the weapon tag")
    weapon_names.add("minecraft:golden_axe")
    weapon_names.add("#minecraft:axes")
    out["pubb/tags/item/loot_runtime/weapon.json"] = {"replace": False, "values": sorted(weapon_names)}
    return out



def _rt_text_diff(expected, got):
    el = expected.splitlines()
    gl = got.splitlines()
    for i in range(max(len(el), len(gl))):
        a = el[i] if i < len(el) else "<missing line>"
        b = gl[i] if i < len(gl) else "<missing line>"
        if a != b:
            return "line " + str(i + 1) + " expected " + repr(a) + ", got " + repr(b)
    return "content differs only in trailing newline"


def check_runtime(docs):
    """Exact independent rebuild + file-set + recursive wiring assertions."""
    expected = rt_expected_files(docs)
    root_rels = (
        "pubb/function/loot/runtime", "pubb/loot_table/loot_runtime",
        "pubb/tags/item/loot_runtime", "pubb/tags/block/loot_runtime",
        "pubb/advancement/loot_runtime",
    )
    actual = set()
    for rr in root_rels:
        root = DATA / rr
        if root.is_dir():
            for p in root.rglob("*"):
                if p.is_file():
                    actual.add(p.relative_to(DATA).as_posix())
    exp = set(expected)
    for rel in sorted(exp - actual):
        fail("missing runtime file: data/" + rel)
    for rel in sorted(actual - exp):
        fail("unexpected runtime file: data/" + rel)

    mismatches = 0
    for rel in sorted(exp & actual):
        p = DATA / rel
        want = expected[rel]
        try:
            got_text = p.read_text(encoding="utf-8")
        except Exception as exc:
            fail("cannot read runtime file data/" + rel + ": " + str(exc))
            continue
        if rel.endswith(".json"):
            try:
                got_obj = json.loads(got_text)
            except Exception as exc:
                fail("invalid runtime JSON data/" + rel + ": " + str(exc))
                continue
            if got_obj != want:
                mismatches += 1
                if mismatches <= 20:
                    fail("runtime JSON differs from independent rebuild: " + rel
                         + " expected=" + json.dumps(want, ensure_ascii=False, separators=(",", ":"))
                         + " got=" + json.dumps(got_obj, ensure_ascii=False, separators=(",", ":")))
        elif got_text != want:
            mismatches += 1
            if mismatches <= 20:
                fail("runtime function differs from independent rebuild: " + rel
                     + " (" + _rt_text_diff(want, got_text) + ")")
    if mismatches > 20:
        fail(str(mismatches) + " runtime files differ from independent rebuild (first 20 shown)")

    counts = {
        "functions": sum(1 for r in actual if r.endswith(".mcfunction")),
        "lamp_tables": sum(1 for r in actual if "/loot_table/loot_runtime/lamp/" in r),
        "item_tags": sum(1 for r in actual if "/tags/item/loot_runtime/" in r),
        "block_tags": sum(1 for r in actual if "/tags/block/loot_runtime/" in r),
        "advancements": sum(1 for r in actual if "/advancement/loot_runtime/" in r),
    }
    STATS["runtime_files"] = counts
    expected_function_count = sum(1 for rel in expected if rel.endswith(".mcfunction"))
    for key, want_n in (("functions", expected_function_count), ("lamp_tables", 8),
                        ("item_tags", 1), ("block_tags", 0), ("advancements", 1)):
        if counts[key] != want_n:
            fail("runtime " + key + " count is " + str(counts[key]) + ", expected " + str(want_n))
    if sum(counts.values()) != len(expected):
        fail("runtime owned file count is " + str(sum(counts.values())) + ", expected " + str(len(expected)))

    # Directly assert the regression that used to silently skip pending items:
    # every runtime function that uses $(placeholder) must be called with storage.
    fn_texts = {}
    for rel in actual:
        if rel.startswith("pubb/function/loot/runtime/") and rel.endswith(".mcfunction"):
            fn_texts[rel[len("pubb/function/"):-len(".mcfunction")]] = (DATA / rel).read_text(encoding="utf-8")
    # id pubb:loot/runtime/enchant/slot -> key loot/runtime/enchant/slot
    macro_ids = {("pubb:" + k) for k, txt in fn_texts.items() if any(line.startswith("$") for line in txt.splitlines())}
    macro_call_sites = 0
    for key, txt in fn_texts.items():
        for n, line in enumerate(txt.splitlines(), 1):
            parts = line.split("function ")
            for part in parts[1:]:
                target = part.split()[0] if part.split() else ""
                if target in macro_ids:
                    macro_call_sites += 1
                    rest = part[len(target):].strip()
                    if rest != "with storage pubb:loot_rt":
                        fail("macro function " + target + " is called without storage arguments at "
                             + key + ".mcfunction:" + str(n) + " (tail: " + repr(rest) + ")")
    STATS["runtime_macro_functions"] = len(macro_ids)
    STATS["runtime_macro_call_sites"] = macro_call_sites
    # Only the lamp runtime remains and it uses no macro functions.
    if macro_ids or macro_call_sites:
        fail("unexpected runtime macro functions after mixed-potion removal: " + repr(sorted(macro_ids)))
    retired_files = {
        "pubb/advancement/loot_runtime/container_open.json",
        "pubb/function/loot/runtime/container/open.mcfunction",
        "pubb/function/loot/runtime/container/flush.mcfunction",
        "pubb/function/loot/runtime/container/scan.mcfunction",
        "pubb/tags/block/loot_runtime/container.json",
    }
    if retired_files & actual:
        fail("opened-container scanning files must be removed: " + repr(sorted(retired_files & actual)))
    if any("rims_loot_open_scan" in text for text in fn_texts.values()):
        fail("runtime functions must not tag players for nearby loot-container scans")
    if "loot/runtime/tick" in fn_texts:
        fail("runtime/tick must be removed; the lamp is event-driven and needs no tick scan")
    root_tick = (DATA / "pubb/function/tick.mcfunction").read_text(encoding="utf-8")
    if "pubb:loot/runtime/tick" in root_tick:
        fail("root tick.mcfunction still invokes removed loot runtime tick")
    for key, txt in fn_texts.items():
        for retired in ("#loot_ray", "rims_loot_open_anchor", RT_FN + "/container/mark",
                        "schedule function " + RT_FN, "rims_pending", "rims_ench", RT_FN + "/enchant/"):
            if retired in txt:
                fail("retired ray/marker/schedule hook still present in " + key + ": " + retired)
    if any("/enchant/" in rel for rel in actual):
        fail("runtime enchantment scan files must be removed; tables now enchant items natively")
    # The advancement fires before native fill; the tag is consumed on the next
    # normal server tick, when all 27 real container slots have already been
    # populated.  Exact open/flush/tick rebuild above prevents partial wiring.
    # No runtime write may silently fall back to the direct entity target.  These
    # are exactly the sites that previously ignored opened-box pending items.
    bad_target = []
    for key, txt in fn_texts.items():
        for n, line in enumerate(txt.splitlines(), 1):
            if "item modify entity @s" in line or "if items entity @s $(slot)" in line:
                bad_target.append(key + ".mcfunction:" + str(n))
            if "$(slot)" in line and "item modify" in line and "item modify $(item_target) $(slot)" not in line:
                bad_target.append(key + ".mcfunction:" + str(n) + " (slot write without item_target)")
    if bad_target:
        fail("hard-coded/slot-only item targets remain in runtime: " + repr(bad_target[:12]))

    # The airdrop artifact is now an ordinary first pool of the native draw table,
    # not a placement-time insert or replacement.  setblock only places the box
    # carrying draw/carepackage and then marks cp_placed.  The checker's hard
    # capacity proof (artifact + one three-category supplies roll <= 27 slots)
    # is what keeps that native roll safe from LootTable.fill's overflow discard.
    place_rel = "pubb/function/loot/carepackage/place.mcfunction"
    place_path = DATA / place_rel
    if not place_path.is_file():
        fail("missing airdrop placement function: data/" + place_rel)
    else:
        place_cmds = []
        for ln in place_path.read_text(encoding="utf-8").splitlines():
            s = ln.strip()
            if s and not s.startswith("#"):
                place_cmds.append(s)
        box = 'minecraft:red_shulker_box{CustomName:{text:"CarePackage",color:"#fe5533",bold:true},LootTable:"pubb:draw/carepackage"}'
        setblock_cmd = '$execute in pubb:arena run setblock $(x) $(y) $(z) ' + box + ' replace'
        mark_cmd = '$execute in pubb:arena run execute if block $(x) $(y) $(z) minecraft:red_shulker_box run scoreboard players set cp_placed drop_info 1'
        if place_cmds != [setblock_cmd, mark_cmd]:
            fail("data/" + place_rel + ": expected exactly [native setblock draw/carepackage box, set cp_placed] in that order, with no insert/replacement command; got " + repr(place_cmds))
        if any("loot insert" in c or "data merge" in c or "item replace" in c for c in place_cmds):
            fail("data/" + place_rel + ": placement-triggered insertion/replacement is forbidden")
        STATS["care_place_native_setblock_only"] = True

    # Hooks and the full load/tick chain must actually reach the runtime.
    hooks = (
        ("pubb/function/load.mcfunction", "function pubb:loot/runtime/load"),
    )
    for rel, call in hooks:
        p = DATA / rel
        if not p.is_file():
            fail("missing runtime hook file: data/" + rel)
            continue
        lines = [ln.strip() for ln in p.read_text(encoding="utf-8").splitlines() if ln.strip()]
        if lines.count(call) != 1:
            fail("runtime hook " + call + " must occur exactly once in data/" + rel + ", got " + str(lines.count(call)))
        if not lines or lines[-1] != call:
            fail("runtime hook " + call + " must be the final non-empty line of data/" + rel)
    for phase in ("load", "tick"):
        tagp = DATA / "minecraft/tags/function" / (phase + ".json")
        try:
            vals = load(tagp).get("values", [])
        except Exception as exc:
            fail("cannot read function tag " + str(tagp) + ": " + str(exc))
            vals = []
        if vals.count("rims:" + phase) != 1:
            fail("function tag " + phase + ".json must dispatch rims:" + phase + " exactly once")
    entry = {
        "load": ("data/rims/function/load.mcfunction", "function pubb:load"),
        "tick": ("data/rims/function/tick.mcfunction", "execute in pubb:arena run function pubb:tick"),
    }
    for phase, (rel, call) in entry.items():
        p = DATA / rel.split("data/", 1)[1]
        if not p.is_file():
            fail("missing root function: " + rel)
            continue
        lines = [ln.strip() for ln in p.read_text(encoding="utf-8").splitlines() if ln.strip()]
        if lines.count(call) != 1:
            fail(rel + " must call " + call + " exactly once")



# ---------------------------------------------------------------------------
# Entry point
# ---------------------------------------------------------------------------
def main(argv=None):
    import traceback
    global ROOT, DATA, LT, SRC, CATS, RARE
    argv = list(sys.argv[1:] if argv is None else argv)
    reset_state()
    ROOT = Path(__file__).resolve().parents[1]
    if argv:
        cand = Path(argv[0]).resolve()
        if not (cand / "data").is_dir():
            print("ERROR: repository root argument has no data/ directory: " + str(cand))
            return 2
        ROOT = cand
        if len(argv) > 1:
            print("ERROR: too many arguments")
            return 2
    DATA = ROOT / "data"
    LT = DATA / "pubb/loot_table"
    SRC = ROOT / "loot_source/pubb"
    try:
        CATS = load(SRC / "categories.json")
        RARE = load(SRC / "rarity.json")
    except Exception as exc:
        print("ERROR: cannot read locked loot_source metadata: " + str(exc))
        return 2
    try:
        check_metadata()
        expected = build_expected()
        design_expected = build_design_expected()
        docs = {}
        check_owned_and_snapshot(expected, docs)
        static_arrow_helper = LT / "artifact/showcase/ssg_8000_arrows_artifact.json"
        docs["artifact/showcase/ssg_8000_arrows_artifact"] = load(static_arrow_helper)
        check_pool_shapes(docs)
        check_integer_uniforms(docs)
        check_static_integer_pmfs()
        check_integer_uniform_pmfs(design_expected, docs)
        check_weight_audits()
        check_reference_graph(docs)
        check_labels_and_stamps(docs)
        check_durability_rules(docs)
        check_enchantment_modifiers()
        check_high_level_tables(design_expected)
        check_blocks(docs)
        check_weapon_pool_weights(design_expected)
        check_food(design_expected)
        check_ammo(design_expected)
        check_potions(design_expected)
        check_artifacts_rockets(design_expected)
        check_unstackable_hard_constraints(docs)
        check_capacity_observation(docs)
        check_source_leftovers()
        check_infinite_classification(docs)
        check_runtime(docs)
    except Exception:
        traceback.print_exc()
        fail("checker aborted with an internal exception (see traceback above)")
    print("== PUBB loot independent semantic checker ==")
    print("root:", ROOT)
    if "owned" in STATS:
        print("owned generated files:", sum(STATS["owned"].values()), STATS["owned"])
    for k in ("pools", "max_pool_weight_total", "quantized_design_pools", "max_weight_quantization_error", "item_leaves", "durable_offer_entries", "native_enchanted_item_families", "enchant_modifier_files", "enchant_sampler_slots", "enchant_trident_exclusive_trio", "integer_uniform_providers", "native_food_count_uniforms", "native_block_count_uniforms", "block_groups", "block_ordinary_candidates", "block_infinite_candidates", "static_integer_quantity_families", "material_stack_count_families", "material_pool_rolls", "material_pool_expected_pieces", "material_pool_max_mean_error", "material_pool_max_tint_mean_error", "material_pool_max_ratio_error", "uniform_count_pmfs", "uniform_roll_pmfs", "loot_table_refs", "roll_routes", "reachable_from_draw", "care_artifact_entries", "care_tier_artifact_refs", "care_tier_reachable_artifact_leaves", "care_supply_category_set_tables", "care_supply_category_inclusion_percent", "care_bulk_tables", "care_supply_min_stacks", "care_supply_max_stacks", "care_artifact_max_stacks", "care_total_min_stacks", "care_total_max_stacks", "care_capacity_headroom_slots", "care_place_native_setblock_only", "stack_limit_one_leaves", "legacy_hit_percent", "rocket_max_per_box", "rocket_per_box_percent", "rocket_each_per_box_percent", "rocket_conditional_on_weapon_percent", "rocket_box_event_count_formula", "runtime_files", "runtime_tactic_marked_entries", "runtime_tactic_marked_bases", "runtime_macro_functions", "runtime_macro_call_sites", "infinite_source_templates", "infinite_producer_function_refs", "infinite_producer_functions", "infinite_generated_entries"):
        if k in STATS:
            print(k + ":", STATS[k])
    if "draw_worst_slot_upper_bound" in STATS:
        print("capacity upper bound by draw:", STATS["draw_worst_slot_upper_bound"], "(ordinary tiers are advisory: vanilla may discard > 27 slots; draw/carepackage is a HARD proven native <= 27 least upper bound including the artifact)")
    if "generated_but_not_reachable_from_draw" in STATS:
        print("generated leaf tables not reachable from draw entry points (informational):", len(STATS["generated_but_not_reachable_from_draw"]), STATS["generated_but_not_reachable_from_draw"])
    for w in WARNINGS:
        print("WARN:", w)
    if ERRS:
        print("FAIL:", len(ERRS), "error(s)")
        for e in ERRS[:60]:
            print(" -", e)
        if len(ERRS) > 60:
            print(" ... and", len(ERRS) - 60, "more")
        return 1
    print("OK: generated loot tables and lamp runtime match independent rebuilds; semantic, reference, quantity and wiring checks passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
