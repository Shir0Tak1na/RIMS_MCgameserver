#!/usr/bin/env python3
"""Build the redesigned PUBB loot tables and their deterministic generated runtime.

Run: python tools/build_loot.py [--check]
The editable design metadata lives in loot_source/pubb/{categories,rarity}.json.
Static item templates (artifact/, food/, tainted/, item/) are source assets, not build output.
"""
from pathlib import Path
from fractions import Fraction
from math import factorial, gcd, lcm
import argparse, copy, hashlib, json, shutil, sys
from itertools import combinations, product

REPO = Path(__file__).resolve().parents[1]
SRC = REPO / "loot_source/pubb"
DATA = REPO / "data"
LT = DATA / "pubb/loot_table"
RUNTIME = DATA / "pubb/function/loot/runtime"
RUNTIME_LT = LT / "loot_runtime"
RUNTIME_TAGS = DATA / "pubb/tags/item/loot_runtime"
RUNTIME_BLOCK_TAGS = DATA / "pubb/tags/block/loot_runtime"
RUNTIME_ADV = DATA / "pubb/advancement/loot_runtime"
HOOK_FILES = {
    DATA / "pubb/function/load.mcfunction": "function pubb:loot/runtime/load",
    DATA / "pubb/function/tick.mcfunction": "function pubb:loot/runtime/tick",
}
ALIASES = [LT / n for n in ("poor.json", "medium.json", "rich.json", "care_package.json")] + [DATA / "opencase/loot_table" / n for n in ("poor.json", "medium.json", "rich.json")]
OWNED_DIRS = [LT / "tier", LT / "offer", LT / "draw", LT / "roll", LT / "tint", LT / "internal", RUNTIME,
              RUNTIME_LT, RUNTIME_TAGS, RUNTIME_BLOCK_TAGS, RUNTIME_ADV]
LEGACY_PATHS = [LT / n for n in ("legacy.json", "bonus.json", "bonus", "poor", "medium", "rich", "materials", "cocktails.json", "cocktails", "artifact_reduced.json", "tactical.json", "not_today.json", "gift")] + [DATA / "opencase/loot_table"]
TIERS = ("rare", "epic", "legendary")
FALLBACK = ("common",)


def load(p):
    return json.loads(Path(p).read_text(encoding="utf-8"))


def dump(o):
    return json.dumps(o, ensure_ascii=False, indent=2) + "\n"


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


# A loot pool's weights are summed into a Java int before nextInt(total).  An
# unbounded exact lcm reduction can produce 11-digit sums for the block offers,
# overflow that int (totalWeight becomes negative), and make the box throw and
# open empty.  Keep exact small ratios; only quantize the few very large ones.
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
        # Quantize equal design weights identically so expanded equal-probability
        # outcomes remain equal even in very large pools.
        total_f = sum(fs)
        target = WEIGHT_QUANTIZE_TOTAL
        raw = [f * target / total_f for f in fs]
        iw = []
        for value in raw:
            whole, remainder = divmod(value.numerator, value.denominator)
            iw.append(max(1, whole + int(2 * remainder >= value.denominator)))
        g = gcd(*iw)
        iw = [w // g for w in iw]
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
    for entry, weight in zip(entries, weights):
        entry["weight"] = weight // divisor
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
    """Append one empty outcome at the requested probability in every pool."""
    for pool in obj.get("pools", []):
        entries = pool.get("entries", [])
        total = sum(Fraction(entry.get("weight", 1)) for entry in entries)
        empty_weight = total * probability / (1 - probability)
        entries.append({"type": "minecraft:empty", "weight": empty_weight})
        pool["entries"] = normalize_entries(entries)
    return obj


# Outer category weights in percent. Every row sums to exactly 100.
OUTER = {
    "rare": {"weapon": 9, "armor": 10, "tool": 16, "tactic": 11, "material": 7, "block": 12, "food": 15, "ammo": 12, "potion": 8},
    "epic": {"weapon": 6, "armor": 13, "tool": 13, "tactic": 16, "material": 10, "block": 10, "food": 9, "ammo": 7, "potion": 16},
    "legendary": {"weapon": 6, "armor": 11, "tool": 9, "tactic": 16, "material": 20, "block": 16, "food": 10, "ammo": 5, "potion": 7},
}
CATEGORY_DRAWS = {"rare": 12, "epic": 14, "legendary": 16}
CATS = load(SRC / "categories.json")
RARE = load(SRC / "rarity.json")
assert CATS["infinite"]["english"] == "Infinite" and RARE["iridescent"]["english"] == "IRIDESCENT"


def item_base_name(e):
    return short(e["name"])


ROCKETS = ["firework_crossbow", "ext_rocket_blast", "ext_rocket_cluster", "ext_rocket_cobweb", "ext_rocket_emt", "ext_rocket_impact", "ext_rocket_pearl", "ext_rocket_purge"]
MATS_PREFIX = {"wood": "wooden", "stone": "stone", "copper": "copper", "iron": "iron", "gold": "golden", "diamond": "diamond", "netherite": "netherite", "leather": "leather", "chainmail": "chainmail"}


ENCHANT_CANDIDATES = {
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
ENCHANT_COUNT_WEIGHTS = (5, 4, 3, 2, 1)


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
    options = ["minecraft:" + enchantment for enchantment in ENCHANT_CANDIDATES[cls]]
    entries = []
    for count, count_weight in enumerate(ENCHANT_COUNT_WEIGHTS, start=1):
        variant = copy.deepcopy(entry)
        modifiers = copy.deepcopy(retained)
        modifiers.extend({
            "type": "minecraft:enchant_randomly",
            "options": options,
            "only_compatible": False,
        } for _ in range(count))
        modifiers.append(copy.deepcopy(mending[0]))
        setmods(variant, modifiers)
        variant["weight"] = Fraction(weight) * Fraction(count_weight, sum(ENCHANT_COUNT_WEIGHTS))
        entries.append(variant)
    return entries


def add_enchanted_item(entries, item, rarity, category, cls, weight):
    base = fresh_item(item, rarity, category)
    entries.extend(enchantment_variants(base, cls, weight))


def build_weapon(tier, care=False):
    entries = []
    if not care:
        for name in ROCKETS:
            e = stamp(read_stock("pubb:item/" + name), tier, "weapon", RARE, CATS)
            e["weight"] = Fraction(5, 100 * len(ROCKETS))
            entries.append(e)
    add_enchanted_item(entries, "bow", tier, "weapon", "bow", Fraction(7, 100) * Fraction(2, 3))
    add_enchanted_item(entries, "crossbow", tier, "weapon", "crossbow", Fraction(7, 100) * Fraction(1, 3))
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
            add_enchanted_item(entries, item, tier, "weapon", cls, Fraction(88, 100) * share * subshare)
    if not care:
        assert sum(Fraction(e.get("weight", 1)) for e in entries) == 1, tier
    return make_offer(entries)


def build_armor(tier):
    entries = []
    add_enchanted_item(entries, "shield", tier, "armor", "shield", Fraction(8, 100))
    shares = {
        "rare": {"leather": Fraction(2, 6), "copper": Fraction(2, 6), "gold": Fraction(1, 6), "iron": Fraction(1, 6)},
        "epic": {"copper": Fraction(2, 11), "iron": Fraction(5, 11), "chainmail": Fraction(3, 11), "diamond": Fraction(1, 11)},
        "legendary": {"iron": Fraction(6, 30), "chainmail": Fraction(15, 30), "diamond": Fraction(8, 30), "netherite": Fraction(1, 30)},
    }[tier]
    for mat, share in shares.items():
        for piece, cls in (("helmet", "helmet"), ("chestplate", "chestplate"), ("leggings", "leggings"), ("boots", "boots")):
            item = MATS_PREFIX[mat] + "_" + piece
            add_enchanted_item(entries, item, tier, "armor", cls, Fraction(92, 100) * share * Fraction(1, 4))
    return make_offer(entries)


def build_tool(tier):
    entries = []
    add_enchanted_item(entries, "shears", tier, "tool", "shears", Fraction(1, 15))
    shares = {
        "rare": {"wood": Fraction(1, 3), "stone": Fraction(1, 6), "copper": Fraction(1, 6), "gold": Fraction(1, 6), "iron": Fraction(1, 6)},
        "epic": {"stone": Fraction(1, 11), "copper": Fraction(1, 11), "diamond": Fraction(1, 11), "gold": Fraction(4, 11), "iron": Fraction(4, 11)},
        "legendary": {"gold": Fraction(7, 20), "iron": Fraction(7, 20), "diamond": Fraction(4, 15), "netherite": Fraction(1, 30)},
    }[tier]
    for typ, tw in (("axe", 3), ("pickaxe", 5), ("shovel", 5), ("hoe", 1)):
        for mat, share in shares.items():
            item = MATS_PREFIX[mat] + "_" + typ
            add_enchanted_item(entries, item, tier, "tool", typ, Fraction(tw, 15) * share)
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
    """Tag this generated tactic so the lamp can identify it after pickup.

    Base item IDs are not sufficient: the tactics intentionally reuse ordinary
    buckets, boats, dyes and other vanilla items.  A lore suffix alone cannot be
    queried with a custom_data predicate, so stamp a provenance key here and
    merge it with the stock item's existing custom data.
    """
    sc = next(m for m in mods(entry) if mtype(m) == "set_components")
    cs = sc.setdefault("components", {})
    data = {}
    for k in [k for k in cs if short(k) == "custom_data"]:
        part = cs.pop(k)
        assert isinstance(part, dict), (entry.get("name"), k)
        data.update(part)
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
            # Infinite templates carry their own IRIDESCENT/Infinite stamps.  They are
            # also used directly by refill and compatibility-give functions, so the
            # canonical source must already be classified; stamping here would both
            # duplicate the labels and leave those runtime paths unclassified.
            e = mark_tactic(read_stock("pubb:artifact/infinite/" + inf))
            e["weight"] = gs * Fraction(1, 50) / units
            entries.append(e)
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": normalize_high_precision_entries(entries)}
    ]}


MATERIAL_TINT_BASES = ["feather", "stick", "string", "flint", "leather", "coal", "paper", "charcoal", "clay_ball", "brick", "gunpowder", "redstone", "book", "quartz", "slime_ball", "amethyst_shard"]


METAL_WEIGHTS = {
    "rare": {"copper_ingot": 30, "iron_ingot": 30, "gold_ingot": 20, "diamond": 10},
    "epic": {"copper_ingot": 18, "iron_ingot": 27, "gold_ingot": 27, "diamond": 18},
    "legendary": {"copper_ingot": 45, "iron_ingot": 90, "gold_ingot": 90, "diamond": 135},
}


def metal_count_max(tier, item):
    base_max = {"rare": 4, "epic": 6, "legendary": 8}[tier]
    return base_max if item == "diamond" else base_max * 2


def build_metal_offer(tier):
    entries = [fresh_item(name, tier, "material", count=(1, metal_count_max(tier, name)), weight=weight)
               for name, weight in METAL_WEIGHTS[tier].items()]
    return make_offer(entries)


def build_material(tier, care=False):
    tint_tier = "carepackage" if care else tier
    oent = [as_ref(f"pubb:tint/material/{tint_tier}/{base}", 45) for base in MATERIAL_TINT_BASES]
    oent.append({"type": "minecraft:empty", "weight": 80})
    return {"type": "minecraft:generic", "pools": [{"rolls": 1, "entries": normalize_entries(oent)}]}


CARE_MATERIAL_TINT_KMAX = 12


def build_tint_material_helpers(tier, base):
    """One shared deterministic item template per kind and fixed stack count.
    The binomial outcome table only references these templates, so the long
    name/lore/components are serialized once per (tier, base, kind, count)
    instead of once per outcome (which repeated each template up to 8.5 times).
    """
    kmax = {"rare": 8, "epic": 12, "legendary": 16}[tier]
    normal_item = fresh_item(base, tier, "material")
    tainted_templates = []
    for template in read_stock_variants("pubb:tainted/" + base):
        t = stamp(template, "iridescent", "material", RARE, CATS)
        setmods(t, [m for m in mods(t) if mtype(m) != "set_count"])
        t.pop("weight", None)
        tainted_templates.append(t)
    assert len({json.dumps(t, sort_keys=True, ensure_ascii=False) for t in tainted_templates}) == 1, base
    tainted_item = tainted_templates[0]
    out = {}
    for kind, item in (("normal", normal_item), ("tainted", tainted_item)):
        for count in range(1, kmax + 1):
            e = copy.deepcopy(item)
            setmods(e, [m for m in mods(e) if mtype(m) != "set_count"])
            e.pop("weight", None)
            e.pop("quality", None)
            with_count(e, count)
            rel = f"internal/material/{tier}/{base}/{kind}_{count}"
            out[rel] = {"type": "minecraft:generic", "pools": [{"rolls": 1, "entries": [e]}]}
    # A mixed normal+iridescent outcome is ONE weighted choice at the top level.
    # Vanilla group/sequence entries do NOT emit every child in a roll; they pick
    # one. A referenced table with two real independent pools DOES emit both
    # stacks, so each mixed (K,T) gets its own tiny two-pool table.
    for k in range(2, kmax + 1):
        for t in range(1, k):
            normal_ref = as_ref(f"pubb:internal/material/{tier}/{base}/normal_{k - t}")
            tainted_ref = as_ref(f"pubb:internal/material/{tier}/{base}/tainted_{t}")
            out[f"internal/material/{tier}/{base}/mixed_{k}_{t}"] = {"type": "minecraft:generic", "pools": [{"rolls": 1, "entries": [normal_ref]}, {"rolls": 1, "entries": [tainted_ref]}]}
    return out


def build_tint_material(tier, base, care=False):
    kmax = CARE_MATERIAL_TINT_KMAX if care else {"rare": 8, "epic": 12, "legendary": 16}[tier]
    if care:
        # Legacy carepackage tint copy: not reachable from any draw entry point.
        # Keep its original weighted rolls and 1..6 stock counts byte-identical.
        tainted_stock = read_stock_variants("pubb:tainted/" + base)
        entries = [fresh_item(base, tier, "material", weight=9)]
        variant_weight = Fraction(1, len(tainted_stock))
        for template in tainted_stock:
            t = stamp(template, "iridescent", "material", RARE, CATS)
            t["weight"] = variant_weight
            entries.append(t)
        return rawwith(entries, (1, kmax))
    # Correct order: choose the material and its piece count K first (K uniform
    # over 1..kmax).  Then EACH of the K pieces independently becomes iridescent
    # with probability 1/10.  For a given K, exactly T pieces are iridescent with
    # binomial probability C(K,T) * 9^(K-T) / 10^K.  A roll returns one normal
    # stack of K-T pieces plus one iridescent stack of T pieces (absent when 0).
    # The stacks reference shared deterministic templates from
    # build_tint_material_helpers; only tiny weighted references live here.
    prefix = f"pubb:internal/material/{tier}/{base}/"
    entries = []
    for k in range(1, kmax + 1):
        for t in range(0, k + 1):
            normal_count = k - t
            if normal_count and t:
                # One weighted choice; the referenced two-pool table emits both stacks.
                entry = as_ref(prefix + f"mixed_{k}_{t}")
            elif normal_count:
                entry = as_ref(prefix + f"normal_{normal_count}")
            else:
                entry = as_ref(prefix + f"tainted_{t}")
            entry["weight"] = (Fraction(factorial(k), factorial(t) * factorial(k - t))
                               * Fraction(9 ** normal_count, 10 ** k * kmax))
            entries.append(entry)
    return {"type": "minecraft:generic", "pools": [{"rolls": 1, "entries": normalize_high_precision_entries(entries)}]}


BLOCK_GROUPS = {
    "soil": ["clay", "coarse_dirt", "dirt", "grass_block", "gravel", "mud", "mycelium", "podzol", "red_sand", "rooted_dirt", "sand", "snow_block", "soul_sand", "soul_soil"],
    "decor": ["acacia_log", "acacia_planks", "bamboo_block", "bamboo_mosaic", "bamboo_planks", "barrel", "birch_log", "birch_planks", "bookshelf", "cartography_table", "cherry_log", "cherry_planks", "chest", "crafting_table", "crimson_planks", "crimson_stem", "dark_oak_log", "dark_oak_planks", "fletching_table", "jungle_log", "jungle_planks", "mangrove_log", "mangrove_planks", "oak_log", "oak_planks", "oak_slab", "oak_stairs", "pale_oak_log", "smithing_table", "spruce_log", "spruce_planks", "spruce_slab", "spruce_stairs", "warped_planks", "warped_stem"],
    "rare": ["amethyst_block", "andesite", "anvil", "basalt", "blackstone", "blackstone_slab", "blackstone_stairs", "bricks", "calcite", "chiseled_deepslate", "chiseled_stone_bricks", "cobbled_deepslate", "cobblestone", "cobblestone_slab", "cobblestone_stairs", "conduit", "cracked_stone_bricks", "crying_obsidian", "cut_copper_slab", "cut_copper_stairs", "dark_prismarine", "deepslate", "deepslate_brick_slab", "deepslate_brick_stairs", "deepslate_bricks", "deepslate_tile_slab", "deepslate_tile_stairs", "deepslate_tiles", "diorite", "enchanting_table", "end_stone", "end_stone_bricks", "gilded_blackstone", "granite", "gray_terracotta", "lantern", "magma_block", "mossy_cobblestone", "mossy_stone_bricks", "mud_bricks", "nether_bricks", "netherrack", "obsidian", "orange_terracotta", "polished_blackstone_slab", "polished_blackstone_stairs", "polished_deepslate", "prismarine", "purpur_block", "purpur_pillar", "quartz_block", "quartz_bricks", "quartz_slab", "quartz_stairs", "red_sandstone", "redstone_block", "respawn_anchor", "sandstone", "sandstone_slab", "sandstone_stairs", "smooth_basalt", "smooth_sandstone", "stone", "stone_brick_slab", "stone_brick_stairs", "stone_bricks", "terracotta", "tuff", "white_terracotta", "yellow_terracotta", "ancient_debris"],
    "high": ["hay_block", "moss_block", "sculk_catalyst", "shroomlight", "sponge", "wet_sponge", "sculk", "beacon", "glass", "tinted_glass", "glowstone", "sea_lantern", "honey_block", "slime_block", "redstone_torch", "reinforced_deepslate", "scaffolding", "torch", "cobweb"] + [c + "_wool" for c in ("black", "blue", "brown", "cyan", "gray", "green", "light_gray", "lime", "magenta", "orange", "pink", "purple", "red", "white", "yellow")] + [c + "_cushion" for c in ("white", "gray", "black", "red", "magenta", "blue")],
}
assert [len(BLOCK_GROUPS[k]) for k in ("soil", "decor", "rare", "high")] == [14, 35, 71, 40], [len(v) for v in BLOCK_GROUPS.values()]
BLOCK_SHARES = {
    "rare": {"soil": 3, "decor": 2, "rare": 1, "high": 1},
    "epic": {"soil": 2, "decor": 3, "rare": 2, "high": 1},
    "legendary": {"soil": 1, "decor": 3, "rare": 3, "high": 2},
}
BLOCK_MEDIUM = set(BLOCK_GROUPS["decor"]) | {
    "amethyst_block", "andesite", "basalt", "blackstone", "blackstone_slab",
    "blackstone_stairs", "bricks", "chiseled_stone_bricks", "cobblestone",
    "cobblestone_slab", "cobblestone_stairs", "cracked_stone_bricks",
    "dark_prismarine", "diorite", "granite", "gray_terracotta",
    "mossy_cobblestone", "mossy_stone_bricks", "mud_bricks", "nether_bricks",
    "orange_terracotta", "polished_blackstone_slab", "polished_blackstone_stairs",
    "prismarine", "purpur_block", "purpur_pillar", "quartz_bricks",
    "smooth_basalt", "smooth_sandstone", "stone", "stone_brick_slab",
    "stone_brick_stairs", "stone_bricks", "terracotta", "tuff",
    "white_terracotta", "yellow_terracotta", "shroomlight",
}
BLOCK_HARD = {
    "anvil", "chiseled_deepslate", "cobbled_deepslate", "conduit",
    "crying_obsidian", "cut_copper_slab", "cut_copper_stairs", "deepslate",
    "deepslate_brick_slab", "deepslate_brick_stairs", "deepslate_bricks",
    "deepslate_tile_slab", "deepslate_tile_stairs", "deepslate_tiles",
    "enchanting_table", "end_stone", "end_stone_bricks", "gilded_blackstone",
    "lantern", "obsidian", "polished_deepslate", "redstone_block",
    "respawn_anchor", "ancient_debris", "sculk_catalyst", "beacon",
    "reinforced_deepslate", "cobweb",
}
BLOCK_NAMES = set().union(*[set(names) for names in BLOCK_GROUPS.values()])
assert not BLOCK_MEDIUM & BLOCK_HARD
assert BLOCK_MEDIUM | BLOCK_HARD <= BLOCK_NAMES
BLOCK_COUNT_RANGES = {
    name: (1, 4) if name in BLOCK_HARD else (1, 8) if name in BLOCK_MEDIUM else (1, 16)
    for name in BLOCK_NAMES
}
INFINITE_BY_BASE = {}


def load_infinite_blocks():
    for p in (LT / "artifact/infinite").glob("b*.json"):
        if p.stem[1:].isdigit():
            e = read_stock("pubb:artifact/infinite/" + p.stem)
            INFINITE_BY_BASE[item_base_name(e)] = "pubb:artifact/infinite/" + p.stem


def build_block(tier, care=False):
    load_infinite_blocks()
    entries = []
    rare = "legendary" if care else None
    for g, share in BLOCK_SHARES[tier].items():
        names = BLOCK_GROUPS[g]
        inf = [INFINITE_BY_BASE[n] for n in names if n in INFINITE_BY_BASE] if not care else []
        units = Fraction(len(names), 1) + Fraction(len(inf), 10)
        gs = Fraction(share, sum(BLOCK_SHARES[tier].values()))
        for n in names:
            entries.append(fresh_item(n, rare, "block", count=BLOCK_COUNT_RANGES[n], weight=gs / units))
        for sid in inf:
            e = read_stock(sid)
            e["weight"] = gs * Fraction(1, 10) / units
            entries.append(e)
    return make_offer(entries)



# ---------------------------------------------------------------------------
# Food: twenty-nine tint families and the direct cake entry.
# ---------------------------------------------------------------------------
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
    set_component(out, "minecraft:suspicious_stew_effects", [
        {"id": "minecraft:" + effect, "duration": duration}
        for effect, duration in [effect] if isinstance(effect, tuple)
    ] if False else [{"id": "minecraft:" + effect[0], "duration": effect[1]}])
    return out


def build_tint_food(tkey, base):
    """A tint family: 90% plain in total and 10% iridescent, with tiered stack counts."""
    care = tkey == "carepackage"
    tier = "legendary" if care else tkey
    assert base != "cake" and base in FOOD_TINT_BASES
    count = food_count(tier, base, care)
    unstackable_servings = base in FOOD_NONSTACK
    stack_count = 1 if unstackable_servings or count == 1 else (1, count)
    rolls = (1, count) if unstackable_servings else 1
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


# ---------------------------------------------------------------------------
# Ammunition: three equal groups, with the stock-verified tipped arrow list.
# ---------------------------------------------------------------------------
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


# ---------------------------------------------------------------------------
# Potions: splash/lingering/one mixed plus the independent experience pool.
# ---------------------------------------------------------------------------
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
    mixed_components = {
        "minecraft:item_name": {"text": "混合药水 | Mixed Potion", "italic": False},
        "minecraft:tooltip_display": {"hidden_components": ["minecraft:potion_contents"]},
        "minecraft:custom_data": {"rims_mix": 1},
        "minecraft:potion_contents": {"custom_effects": []},
    }
    first.append(fresh_item("splash_potion", tier, "potion", weight=1, components=mixed_components))
    assert len(first) == 42
    second = [{"type": "minecraft:empty", "weight": 20},
              fresh_item("experience_bottle", tier, "potion", count=(1, XP_POTION_COUNTS[tier]), weight=80)]
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": normalize_entries(first)},
        {"rolls": 1, "entries": normalize_entries(second)},
    ]}


# ---------------------------------------------------------------------------
# Artifacts, legacy items and the redesigned consumable lamp.
# ---------------------------------------------------------------------------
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
        out["pubb/loot_table/internal/bundle/" + name + "_artifact.json"] = {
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
    }
    # Use an inert, non-block base.  A yellow_shulker_box base registers a
    # BlockItem, whose useOn() places the box on a block and returns before
    # Consumable.startConsuming / consume_item runs.  The item_model component
    # keeps the original yellow shulker-box appearance while right-clicking a
    # block or the air both reaches the consumable component and its trigger.
    components["minecraft:item_model"] = "minecraft:yellow_shulker_box"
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


# ---------------------------------------------------------------------------
# Top-level tiers, per-category promotion routes, draws and compatibility aliases.
# ---------------------------------------------------------------------------
ALL_CATEGORIES = ["weapon", "armor", "tool", "tactic", "material", "block", "food", "ammo", "potion"]


def category_count_patterns(tier):
    # Condition weighted category draws on the per-category cap of two.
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
        weight = Fraction(factorial(draws), 1)
        for count in counts:
            weight /= factorial(count)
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
    category_patterns = category_count_patterns(tier)
    entries = [as_ref("pubb:offer/" + tier + "/category_counts/" + pattern_id, weight)
               for pattern_id, _, weight in category_patterns]
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": [as_ref("pubb:offer/" + tier + "/metal", 1)]},
        {"rolls": 1, "entries": normalize_high_precision_entries(entries)},
    ]}


# A care-package category is rolled 3..4 times.  A 'bulk' table is deliberately
# made from single-stack entries: one roll is exactly one output stack.  Thus
# the five selected categories produce 15..20 supply stacks, plus one guaranteed
# metal stack and up to two artifact stacks (23 total at the worst case).
CARE_BULK_ROLLS = (3, 4)
CARE_CATEGORY_SETS = list(combinations(ALL_CATEGORIES, 5))
CARE_CATEGORY_SET_DIR = "pubb:offer/carepackage/category_sets/"
CARE_BULK_DIR = "pubb:offer/carepackage/bulk/"


def build_care_weapon():
    # Keep rockets at 60% conditional on selecting a weapon stack.
    return make_offer([
        as_ref("pubb:offer/carepackage/rockets", 3),
        as_ref("pubb:offer/carepackage/weapon_core", 2),
    ])


def build_care_supplies():
    # Select one of the 126 unordered category sets uniformly.  A group only
    # picks ONE child; it does not run its children in parallel.  The selected
    # set is therefore a real loot table with FIVE separate pools, each
    # pointing at one category's multi-roll bulk table.
    entries = [as_ref(CARE_CATEGORY_SET_DIR + "_".join(category_set), 1)
               for category_set in CARE_CATEGORY_SETS]
    assert len(entries) == 126
    return make_offer(entries)


def build_tier_carepackage():
    # Native loot only: one artifact roll, one supply-set roll and one metal roll.
    # The worst case is two artifact stacks + 5*4 supply stacks + one metal stack.
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": normalize_entries([as_ref("pubb:offer/carepackage/artifact", 1)])},
        {"rolls": 1, "entries": normalize_entries([as_ref("pubb:offer/carepackage/supplies", 1)])},
        {"rolls": 1, "entries": normalize_entries([as_ref("pubb:offer/carepackage/metal", 1)])},
    ]}


def care_category_set_path(category_set):
    return "pubb/loot_table/offer/carepackage/category_sets/" + "_".join(category_set) + ".json"


def build_care_category_set(category_set):
    assert len(category_set) == 5 and len(set(category_set)) == 5 and all(c in ALL_CATEGORIES for c in category_set)
    return {"type": "minecraft:generic", "pools": [
        {"rolls": 1, "entries": [as_ref(CARE_BULK_DIR + cat, 1)]} for cat in category_set
    ]}


def build_care_bulk(cat):
    """One roll produces exactly one physical output stack."""
    if cat == "weapon":
        # Keep the 3:2 rocket arms: one roll is one launcher or one core weapon.
        entries = copy.deepcopy(build_care_weapon()["pools"][0]["entries"])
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
        raw = build_material("legendary", care=True)
        entries = []
        for outer in raw["pools"][0]["entries"]:
            if outer["type"] != "minecraft:loot_table":
                continue
            base = outer["value"].rsplit("/", 1)[-1]
            inner = build_tint_material("legendary", base, care=True)["pools"][0]["entries"]
            for leaf in inner:
                q = copy.deepcopy(leaf)
                q["weight"] = Fraction(q.get("weight", 1)) * Fraction(outer["weight"], 1)
                with_count(q, (1, CARE_MATERIAL_TINT_KMAX))
                entries.append(q)
        entries = normalize_entries(entries)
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
        # Old selection always gave one potion and gave an XP bottle with p=.8.
        # In the single-stack bulk pool their expected stack ratio is 5:4.
        xp["weight"] = pweight * 4
        entries.append(xp)
        entries = normalize_entries(entries)
    else:
        raise AssertionError(cat)
    assert all(e.get("weight", 1) > 0 for e in entries)
    if cat != "weapon":
        assert all(e.get("type") == "minecraft:item" for e in entries), cat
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


def build_static_expected():
    out = {}
    for tier in TIERS:
        out["pubb/loot_table/offer/" + tier + "/metal.json"] = build_metal_offer(tier)
        out["pubb/loot_table/offer/" + tier + "/weapon.json"] = add_empty_probability(build_weapon(tier))
        out["pubb/loot_table/offer/" + tier + "/armor.json"] = add_empty_probability(build_armor(tier))
        out["pubb/loot_table/offer/" + tier + "/tool.json"] = add_empty_probability(build_tool(tier))
        out["pubb/loot_table/offer/" + tier + "/tactic.json"] = add_empty_probability(build_tactic(tier))
        out["pubb/loot_table/offer/" + tier + "/material.json"] = add_empty_probability(build_material(tier))
        out["pubb/loot_table/offer/" + tier + "/block.json"] = add_empty_probability(build_block(tier))
        out["pubb/loot_table/offer/" + tier + "/food.json"] = add_empty_probability(build_food(tier))
        out["pubb/loot_table/offer/" + tier + "/ammo.json"] = add_empty_probability(build_ammo(tier))
        out["pubb/loot_table/offer/" + tier + "/potion.json"] = add_empty_probability(build_potion(tier))
    out["pubb/loot_table/offer/carepackage/weapon_core.json"] = build_weapon("legendary", care=True)
    out["pubb/loot_table/offer/carepackage/metal.json"] = build_metal_offer("legendary")
    out["pubb/loot_table/offer/carepackage/artifact.json"] = build_care_artifact()
    out["pubb/loot_table/offer/carepackage/rockets.json"] = build_rockets_offer()
    out["pubb/loot_table/offer/carepackage/supplies.json"] = build_care_supplies()
    # Real parallel pools: one uniform five-category set, then one bulk table per category.
    for cat in ALL_CATEGORIES:
        out["pubb/loot_table/offer/carepackage/bulk/" + cat + ".json"] = build_care_bulk(cat)
    for category_set in CARE_CATEGORY_SETS:
        out[care_category_set_path(category_set)] = build_care_category_set(category_set)
    for tier in TIERS:
        for base in MATERIAL_TINT_BASES:
            out["pubb/loot_table/tint/material/" + tier + "/" + base + ".json"] = build_tint_material(tier, base)
            for rel, obj in build_tint_material_helpers(tier, base).items():
                out["pubb/loot_table/" + rel + ".json"] = obj
    for base in MATERIAL_TINT_BASES:
        out["pubb/loot_table/tint/material/carepackage/" + base + ".json"] = build_tint_material("legendary", base, care=True)
    for tkey in list(TIERS) + ["carepackage"]:
        for base in FOOD_TINT_BASES:
            out["pubb/loot_table/tint/food/" + tkey + "/" + base + ".json"] = build_tint_food(tkey, base)
    for tier in TIERS:
        for pattern_id, counts, _ in category_count_patterns(tier):
            out["pubb/loot_table/offer/" + tier + "/category_counts/" + pattern_id + ".json"] = \
                category_count_table(tier, counts)
        out["pubb/loot_table/tier/" + tier + ".json"] = build_tier(tier)
    out["pubb/loot_table/tier/carepackage.json"] = build_tier_carepackage()
    for start in ("rare", "epic"):
        for cat in ALL_CATEGORIES:
            out["pubb/loot_table/roll/" + start + "/" + cat + ".json"] = build_roll(start, cat)
    for tier in list(TIERS) + ["carepackage"]:
        out["pubb/loot_table/draw/" + tier + ".json"] = build_draw(tier)
    for old, target in zip(("poor", "medium", "rich", "care_package"),
                           ("pubb:draw/rare", "pubb:draw/epic", "pubb:draw/legendary", "pubb:draw/carepackage")):
        out["pubb/loot_table/" + old + ".json"] = build_alias(target)
    for old, target in zip(("poor", "medium", "rich"),
                           ("pubb:draw/rare", "pubb:draw/epic", "pubb:draw/legendary")):
        out["opencase/loot_table/" + old + ".json"] = build_alias(target)
    # Compatibility helpers: the old random artifact helper and the old lamp helper now
    # use the redesigned, labelled tables instead of the retired loot pools.
    out.update(artifact_bundle_tables())
    out["pubb/loot_table/artifact.json"] = make_offer(artifact_core_entries())
    lamp = lamp_entry()
    lamp["weight"] = 1
    out["pubb/loot_table/artifact/lamp.json"] = make_offer([lamp])
    return out


COMPAT_PATHS = [LT / "artifact.json", LT / "artifact/lamp.json"]


def build_runtime_files():
    """Deterministic runtime: mixed potions and the lamp.

    Mixed-potion markers are consumed from carried slots; opened containers are
    not scanned or modified by the runtime.
    """
    FN = "pubb:loot/runtime"
    FDIR = "pubb/function/loot/runtime/"
    out = {}

    def put(relpath, text):
        out[FDIR + relpath] = text if text.endswith("\n") else text + "\n"

    def rel(p):
        return p.relative_to(DATA).as_posix()

    direct = ([f"hotbar.{i}" for i in range(9)] + [f"inventory.{i}" for i in range(27)]
              + ["armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand"])
    entity_target = 'data modify storage pubb:loot_rt item_target set value "entity @s"'

    # ------------------------------------------------------------------ lifecycle
    put("load.mcfunction", "scoreboard objectives add rims_loot_rt dummy")
    tick = []
    pattern = "*[minecraft:custom_data~{rims_mix:1}]"
    for source in ("container.*", "armor.*", "weapon.offhand"):
        tick.append("execute as @a if items entity @s " + source + " " + pattern +
                    " run function " + FN + "/mix/scan")
    put("tick.mcfunction", "\n".join(tick))

    # -------------------------------------------------------------- mixed potions
    effects = "speed slowness haste mining_fatigue strength instant_health instant_damage jump_boost nausea regeneration resistance fire_resistance water_breathing invisibility blindness night_vision hunger weakness poison wither health_boost absorption saturation glowing levitation luck unluck slow_falling conduit_power dolphins_grace darkness trial_omen weaving breath_of_the_nautilus".split()
    assert len(effects) == 34

    scan = [entity_target]
    for slotname in direct:
        scan.append('data modify storage pubb:loot_rt slot set value "' + slotname + '"')
        # Both mix/slot and its applicator are macro functions; pass storage arguments.
        scan.append("function " + FN + "/mix/slot with storage pubb:loot_rt")
    put("mix/scan.mcfunction", "\n".join(scan))
    put("mix/slot.mcfunction", "\n".join([
        '$execute if items $(item_target) $(slot) *[minecraft:custom_data~{rims_mix:1}] run function ' + FN + '/mix/begin',
        '$execute if items $(item_target) $(slot) *[minecraft:custom_data~{rims_mix:1}] run item modify $(item_target) $(slot) {"type":"minecraft:set_components","components":{"minecraft:custom_data":{}}}',
    ]))

    begin = ["data modify storage pubb:loot_rt effects set value []",
             "execute store result score #mix_k rims_loot_rt run random value 1..4",
             "scoreboard players set #mix_done rims_loot_rt 0",
             "scoreboard players set #mix_avail rims_loot_rt 34"]
    begin += [f"scoreboard players set #mix_c{i} rims_loot_rt 0" for i in range(34)]
    begin += ["function " + FN + "/mix/pick",
              'data modify storage pubb:loot_rt modifier set value {"type":"minecraft:set_components","components":{"minecraft:potion_contents":{"custom_effects":[]}}}',
              'data modify storage pubb:loot_rt modifier.components."minecraft:potion_contents".custom_effects set from storage pubb:loot_rt effects',
              "function " + FN + "/mix/apply with storage pubb:loot_rt"]
    put("mix/begin.mcfunction", "\n".join(begin))

    mp = ["execute if score #mix_done rims_loot_rt >= #mix_k rims_loot_rt run return 0",
          "execute if score #mix_avail rims_loot_rt matches ..0 run return 0",
          "execute store result score #mix_r rims_loot_rt run random value 0..33"]
    mp += [f"execute if score #mix_r rims_loot_rt matches {i} run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c{i} rims_loot_rt" for i in range(34)]
    mp += ["execute if score #mix_chosen rims_loot_rt matches 1 run return run function " + FN + "/mix/pick",
           "function " + FN + "/mix/select"]
    put("mix/pick.mcfunction", "\n".join(mp))

    ms = [f"execute if score #mix_r rims_loot_rt matches {i} run scoreboard players set #mix_c{i} rims_loot_rt 1" for i in range(34)]
    ms += ["scoreboard players add #mix_done rims_loot_rt 1",
           "scoreboard players remove #mix_avail rims_loot_rt 1"]
    ms += [f'execute if score #mix_r rims_loot_rt matches {i} run data modify storage pubb:loot_rt effect set value "{effect}"' for i, effect in enumerate(effects)]
    ms += ["execute store result storage pubb:loot_rt amp int 1 run random value 0..4",
           "execute store result storage pubb:loot_rt dur int 1 run random value 600..3600",
           "function " + FN + "/mix/append with storage pubb:loot_rt",
           "return run function " + FN + "/mix/pick"]
    put("mix/select.mcfunction", "\n".join(ms))
    put("mix/append.mcfunction", '$data modify storage pubb:loot_rt effects append value {id:"minecraft:$(effect)",amplifier:$(amp),duration:$(dur)}')
    put("mix/apply.mcfunction", "$item modify $(item_target) $(slot) $(modifier)")

    # ------------------------------------------------------------------- the lamp
    adv = {"criteria": {"consumed_item": {"trigger": "minecraft:consume_item",
             "conditions": {"item": {"predicates": {"minecraft:custom_data": {"rims_lamp": True}}}}}},
           "rewards": {"function": FN + "/lamp/use"}}
    out[rel(RUNTIME_ADV / "consumed_lamp.json")] = dump(adv)

    lamp = ["advancement revoke @s only pubb:loot_runtime/consumed_lamp"]
    grants = [("head_armor", "iron_helmet"), ("chest_armor", "iron_chestplate"),
              ("leg_armor", "iron_leggings"), ("foot_armor", "iron_boots"),
              ("axes", "iron_axe"), ("shovels", "iron_shovel"),
              ("pickaxes", "iron_pickaxe"), ("weapon", "iron_sword")]
    for tag, table in grants:
        pred = "#pubb:loot_runtime/weapon" if tag == "weapon" else "#minecraft:" + tag
        tests = " ".join("unless items entity @s " + src + " " + pred for src in ("container.*", "armor.*", "weapon.offhand"))
        lamp.append("execute " + tests + " run loot give @s loot pubb:loot_runtime/lamp/" + table)
    lamp += ["scoreboard players set #lamp_has_tactic rims_loot_rt 0",
             "function " + FN + "/lamp/checkheld",
             "execute if score #lamp_has_tactic rims_loot_rt matches 0 run loot give @s loot pubb:offer/legendary/tactic"]
    put("lamp/use.mcfunction", "\n".join(lamp))
    held = []
    for slotname in direct:
        held.append("execute if items entity @s " + slotname + " *[minecraft:custom_data~{pubb_tactic:1}] run scoreboard players set #lamp_has_tactic rims_loot_rt 1")
    put("lamp/checkheld.mcfunction", "\n".join(held))

    for table, item, cls in (("helmet", "iron_helmet", "helmet"), ("chestplate", "iron_chestplate", "chestplate"),
                             ("leggings", "iron_leggings", "leggings"), ("boots", "iron_boots", "boots"),
                             ("axe", "iron_axe", "axe"), ("shovel", "iron_shovel", "shovel"),
                             ("pickaxe", "iron_pickaxe", "pickaxe"), ("sword", "iron_sword", "sword")):
        base = {"type": "minecraft:item", "name": "minecraft:" + item,
                "modifier": durability_modifiers()}
        obj = {"type": "minecraft:generic", "pools": [{
            "rolls": 1, "entries": normalize_entries(enchantment_variants(base, cls, 1)),
        }]}
        out["pubb/loot_table/loot_runtime/lamp/iron_" + table + ".json"] = dump(obj)

    # The weapon check means every vanilla weapon as well as the special items.
    # Swords/spears/bow/crossbow/trident/mace are covered by the actual offer
    # entries below; #minecraft:axes adds every material of axe (ordinary
    # axes are weapons too, although they are not in the weapon skill offers).
    def item_names(x, names):
        if isinstance(x, dict):
            if x.get("type") == "minecraft:item" and isinstance(x.get("name"), str):
                names.add(x["name"] if ":" in x["name"] else "minecraft:" + x["name"])
            for v in x.values():
                item_names(v, names)
        elif isinstance(x, list):
            for v in x:
                item_names(v, names)

    wnames = set()
    for tier in TIERS:
        item_names(build_weapon(tier), wnames)
    item_names(build_weapon("legendary", care=True), wnames)
    wnames.add("minecraft:golden_axe")  # Kill At Once / K1ll At Once are custom weapons.
    wnames.add("#minecraft:axes")  # Any material of vanilla axe counts, not only the special axe drops.
    out[rel(RUNTIME_TAGS / "weapon.json")] = dump({"replace": False, "values": sorted(wnames)})
    # Idempotently install the single tick/load hooks.  Their complete new text is
    # part of expected state, so build_loot --check catches edits to either file.
    for hook_path, hook_line in HOOK_FILES.items():
        text = hook_path.read_text(encoding="utf-8")
        if hook_line not in [ln.strip() for ln in text.splitlines()]:
            if text and not text.endswith("\n"):
                text += "\n"
            text += hook_line + "\n"
        out[rel(hook_path)] = text
    return out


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
            assert 0 <= low <= high, (entry, count)
            choices = list(range(low, high + 1))
            next_variants = []
            for variant in variants:
                weight = Fraction(variant.get("weight", 1)) / len(choices)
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


def expand_nested_integer_counts(entry, rel, path, helpers):
    if not isinstance(entry, dict):
        return entry
    result = copy.deepcopy(entry)
    children = result.get("children")
    if isinstance(children, list):
        expanded_children = []
        for index, child in enumerate(children):
            child_path = path + ".children." + str(index)
            child = expand_nested_integer_counts(child, rel, child_path, helpers)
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
                for key in ("weight", "quality", "conditions"):
                    if key in helper_source:
                        wrapper[key] = helper_source.pop(key)
                digest = hashlib.sha256((rel + "#nested#" + child_path).encode("utf-8")).hexdigest()[:16]
                helper_id = "pubb:internal/count/" + digest
                helpers["pubb/loot_table/internal/count/" + digest + ".json"] = dump({
                    "type": "minecraft:generic",
                    "pools": [{"rolls": 1, "entries": expand_integer_uniform_counts([helper_source])}],
                })
                wrapper["value"] = helper_id
                child = wrapper
            expanded_children.append(child)
        result["children"] = expanded_children
    return result


def expand_integer_uniforms(expected):
    out = {}
    for rel, content in expected.items():
        if not rel.endswith(".json"):
            out[rel] = content
            continue
        obj = json.loads(content) if isinstance(content, str) else copy.deepcopy(content)
        if not isinstance(obj, dict) or not isinstance(obj.get("pools"), list):
            out[rel] = dump(obj)
            continue
        nested_helpers = {}
        preserve_food_uniforms = rel.startswith("pubb/loot_table/tint/food/")
        for pool_index, pool in enumerate(obj["pools"]):
            entries = [
                expand_nested_integer_counts(entry, rel, "pool." + str(pool_index) + ".entry." + str(entry_index), nested_helpers)
                for entry_index, entry in enumerate(pool.get("entries", []))
            ]
            pool["entries"] = entries if preserve_food_uniforms else expand_integer_uniform_counts(entries)
            rolls = pool.get("rolls")
            if not (isinstance(rolls, dict)
                    and rolls.get("type") == "minecraft:uniform"
                    and isinstance(rolls.get("min"), int)
                    and isinstance(rolls.get("max"), int)):
                continue
            low, high = rolls["min"], rolls["max"]
            assert 1 <= low <= high, (rel, pool)
            if low == high:
                pool["rolls"] = low
                continue
            assert set(pool).issubset({"rolls", "entries"}), (rel, pool)
            digest = hashlib.sha256((rel + "#" + str(pool_index)).encode("utf-8")).hexdigest()[:16]
            helper_id = "pubb:internal/rolls/" + digest
            helper_path = "pubb/loot_table/internal/rolls/" + digest + ".json"
            out[helper_path] = dump({
                "type": "minecraft:generic",
                "pools": [{"rolls": 1, "entries": copy.deepcopy(pool["entries"])}],
            })
            pool["rolls"] = 1
            pool["entries"] = [
                {
                    "type": "minecraft:group",
                    "weight": 1,
                    "children": [as_ref(helper_id) for _ in range(count)],
                }
                for count in range(low, high + 1)
            ]
            pool["entries"] = normalize_entries(pool["entries"])
        out.update(nested_helpers)
        out[rel] = dump(obj)
    return out


def build_expected():
    out = build_static_expected()
    for rel, obj in list(out.items()):
        strip_forbidden_enchantments(obj)
        if not isinstance(obj, str):
            out[rel] = dump(obj)
    out.update(build_runtime_files())
    return expand_integer_uniforms(out)


def owned_actual():
    got = {}
    for d in OWNED_DIRS:
        if d.exists():
            for p in d.rglob("*"):
                if p.is_file():
                    got[p.relative_to(DATA).as_posix()] = p.read_text(encoding="utf-8")
    for p in ALIASES + COMPAT_PATHS:
        if p.exists():
            got[p.relative_to(DATA).as_posix()] = p.read_text(encoding="utf-8")
    for p in HOOK_FILES:
        if p.exists():
            got[p.relative_to(DATA).as_posix()] = p.read_text(encoding="utf-8")
    return got


def stale_legacy(expected):
    stale = []
    for p in LEGACY_PATHS:
        if not p.exists():
            continue
        ps = [p] if not p.is_dir() else [q for q in p.rglob("*") if q.is_file()]
        for q in ps:
            rel = q.relative_to(DATA).as_posix()
            if rel not in expected:
                stale.append(rel)
    return sorted(stale)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    args = ap.parse_args()
    exp = build_expected()
    act = owned_actual()
    if args.check:
        diff = sorted([k for k in exp if k not in act] + [k for k in act if k not in exp] +
                      [k for k in exp if k in act and exp[k] != act[k]])
        legacy = stale_legacy(exp)
        if diff or legacy:
            print("OUT OF DATE", len(diff), "stale legacy", legacy[:50])
            print("\n".join(diff[:80]))
            sys.exit(1)
        print("loot source OK: " + str(len(exp)) + " generated files match source")
        return
    for d in OWNED_DIRS:
        if d.exists():
            shutil.rmtree(d)
    for p in LEGACY_PATHS:
        if p.is_file() or p.is_symlink():
            p.unlink()
        elif p.is_dir():
            shutil.rmtree(p)
    for rel, text in exp.items():
        p = DATA / rel
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(text, encoding="utf-8", newline="\n")
    print("generated " + str(len(exp)) + " files from loot_source/pubb")


if __name__ == "__main__":
    main()
