#!/usr/bin/env python3
"""Validate PUBB loot tables without relying on the generator's own helpers.

Usage: python tools/check_loot.py [repo-root]

Checks:
* every JSON under data/ is strict (no duplicate keys, no NaN/Infinity);
* required structure, positive integer rolls, positive finite weights, no exact
  duplicate entries inside one pool; a missing weight is allowed only on a
  single-entry pool or inside a group whose entries default to weight 1;
* every pubb: reference from JSON and from mcfunction `loot ... loot pubb:...`
  resolves (macro-prefixed ids must match at least one table);
* per-pool empty share is 15% (+/-0.1pp) in every pool of every normal tier
  category offer, including both potion pools.  The legacy draw wrapper pool
  (98% empty) and the carepackage bulk material pool (11/24 empty) are explicit
  exemptions below, not silently skipped;
* tier routes/draws/outer weights, rarity upgrade wrappers, all 126 five-category
  carepackage sets and supplies references, and opencase alias targets;
* every pubb loot table is reachable from a real mcfunction loot reference or a
  canonical draw root (the three opencase aliases and draw/carepackage).
"""
import json
import math
import re
import sys
from collections import defaultdict, deque
from fractions import Fraction
from itertools import combinations
from pathlib import Path

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent)
DATA = ROOT / "data"
LT = DATA / "pubb/loot_table"
ALIAS_DIR = DATA / "opencase/loot_table"
TIERS = ("rare", "epic", "legendary")
CATS = ("weapon", "armor", "tool", "tactic", "material", "block", "food", "ammo", "potion")
OUTER = {
    "rare": {"weapon": 9, "armor": 10, "tool": 16, "tactic": 11, "material": 7, "block": 12, "food": 15, "ammo": 12, "potion": 8},
    "epic": {"weapon": 6, "armor": 13, "tool": 13, "tactic": 16, "material": 10, "block": 10, "food": 9, "ammo": 7, "potion": 16},
    "legendary": {"weapon": 6, "armor": 11, "tool": 9, "tactic": 16, "material": 20, "block": 16, "food": 10, "ammo": 5, "potion": 7},
}
DRAWS = {"rare": 14, "epic": 16, "legendary": 18}
EMPTY_PERCENT = 15
EMPTY_TOLERANCE = Fraction(1, 1000)  # 0.1 percentage point
# Deliberate non-category empty outcomes.  Key = (loot-table id without the
# pubb: prefix, pool index).  Everything else with an empty is rejected.
EMPTY_EXEMPTIONS = {
    ("draw/rare", 1): Fraction(49, 50),              # legacy bonus pool: 98%
    ("draw/epic", 1): Fraction(49, 50),
    ("draw/legendary", 1): Fraction(49, 50),
    ("offer/carepackage/bulk/material", 0): Fraction(11, 24),  # 1760/(2080+1760)
}
REMOVED_EQUIPMENT = {
    "golden_sword", "golden_spear", "wooden_axe", "wooden_pickaxe", "wooden_shovel", "wooden_hoe",
    "leather_helmet", "leather_chestplate", "leather_leggings",
    "golden_helmet", "golden_chestplate", "golden_leggings", "golden_boots",
}
ALIAS_TARGETS = {
    "poor.json": "pubb:draw/rare",
    "medium.json": "pubb:draw/epic",
    "rich.json": "pubb:draw/legendary",
}
POOL_ENTRY_TYPES = {"minecraft:item", "minecraft:loot_table", "minecraft:empty", "minecraft:group"}

errors = []


def fail(message):
    errors.append(str(message))


def reject_constant(token):
    raise ValueError("non-finite JSON constant " + token)


def no_duplicate_keys(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError("duplicate JSON key " + repr(key))
        result[key] = value
    return result


def load(path):
    return json.loads(path.read_text(encoding="utf-8"),
                      object_pairs_hook=no_duplicate_keys,
                      parse_constant=reject_constant)


def walk(value):
    if isinstance(value, dict):
        yield value
        for child in value.values():
            yield from walk(child)
    elif isinstance(value, list):
        for child in value:
            yield from walk(child)


def safe_entries(pool):
    if isinstance(pool, dict) and isinstance(pool.get("entries"), list):
        return pool["entries"]
    return []


def weight_value(entry):
    """Return Fraction weight (default 1) or None when it is not valid."""
    if not isinstance(entry, dict):
        return None
    value = entry.get("weight", 1)
    if isinstance(value, bool) or not isinstance(value, (int, float)):
        return None
    if isinstance(value, float) and not math.isfinite(value):
        return None
    if value <= 0:
        return None
    try:
        return Fraction(str(value))
    except (ValueError, ZeroDivisionError):
        return None


def validate_entry_tree(entry, where):
    if not isinstance(entry, dict):
        fail(where + ": entry is not an object")
        return
    entry_type = entry.get("type")
    if entry_type == "minecraft:item":
        if not isinstance(entry.get("name"), str) or not entry["name"]:
            fail(where + ": item entry needs a non-empty string name")
    elif entry_type == "minecraft:loot_table":
        if not isinstance(entry.get("value"), str) or not entry["value"]:
            fail(where + ": loot_table entry needs a non-empty string value")
    elif entry_type == "minecraft:empty":
        pass
    elif entry_type == "minecraft:group":
        children = entry.get("children")
        if not isinstance(children, list) or not children:
            fail(where + ": group entry needs non-empty children")
            return
        for index, child in enumerate(children):
            validate_entry_tree(child, where + ".children[" + str(index) + "]")
    else:
        fail(where + ": unsupported pool entry type " + repr(entry_type))


def validate_structure(rid, doc):
    if not isinstance(doc, dict):
        fail(rid + ": top-level value is not an object")
        return
    extra = set(doc) - {"type", "pools"}
    if extra:
        fail(rid + ": unexpected top-level keys " + repr(sorted(extra)))
    if doc.get("type") not in ("minecraft:generic", "minecraft:command"):
        fail(rid + ": invalid top-level type " + repr(doc.get("type")))
    pools = doc.get("pools")
    if not isinstance(pools, list) or not pools:
        fail(rid + ": pools must be a non-empty list")
        return
    for pool_index, pool in enumerate(pools):
        where = rid + " pools[" + str(pool_index) + "]"
        if not isinstance(pool, dict):
            fail(where + ": pool is not an object")
            continue
        extra = set(pool) - {"rolls", "entries"}
        if extra:
            fail(where + ": unexpected pool keys " + repr(sorted(extra)))
        rolls = pool.get("rolls")
        if isinstance(rolls, bool) or not isinstance(rolls, int) or rolls <= 0:
            fail(where + ": rolls must be a positive integer, got " + repr(rolls))
        entries = pool.get("entries")
        if not isinstance(entries, list) or not entries:
            fail(where + ": entries must be a non-empty list")
            continue
        if len(entries) > 1:
            for entry_index, entry in enumerate(entries):
                if isinstance(entry, dict) and "weight" not in entry:
                    fail(where + ".entries[" + str(entry_index) + "]: missing weight in a multi-entry pool")
        seen = set()
        for entry_index, entry in enumerate(entries):
            entry_where = where + ".entries[" + str(entry_index) + "]"
            if isinstance(entry, dict) and entry.get("type") not in POOL_ENTRY_TYPES:
                fail(entry_where + ": unsupported pool entry type " + repr(entry.get("type")))
                continue
            validate_entry_tree(entry, entry_where)
            if isinstance(entry, dict):
                key = json.dumps(entry, sort_keys=True, ensure_ascii=False, allow_nan=False)
                if key in seen:
                    fail(entry_where + ": exact duplicate entry inside one pool")
                seen.add(key)
    for node in walk(doc):
        if "weight" in node:
            weight = node["weight"]
            if isinstance(weight, bool) or not isinstance(weight, (int, float)):
                fail(rid + ": non-numeric weight " + repr(weight))
            elif isinstance(weight, float) and not math.isfinite(weight):
                fail(rid + ": non-finite weight " + repr(weight))
            elif weight <= 0:
                fail(rid + ": non-positive weight " + repr(weight))


def pools_of(rid):
    doc = pubb_docs.get(rid)
    if not isinstance(doc, dict) or not isinstance(doc.get("pools"), list):
        return None
    return doc["pools"]


if not LT.is_dir():
    print("FAIL: missing loot dir " + str(LT))
    sys.exit(1)

docs = {}
pubb_docs = {}
for path in sorted(LT.rglob("*.json")):
    try:
        doc = load(path)
    except Exception as exc:
        fail("invalid JSON " + path.relative_to(ROOT).as_posix() + ": " + str(exc))
        continue
    docs[path] = doc
    rid = "pubb:" + path.relative_to(LT).as_posix()[:-5]
    pubb_docs[rid] = doc

alias_docs = {}
if ALIAS_DIR.is_dir():
    for path in sorted(ALIAS_DIR.glob("*.json")):
        try:
            doc = load(path)
        except Exception as exc:
            fail("invalid JSON " + path.relative_to(ROOT).as_posix() + ": " + str(exc))
            continue
        alias_docs[path.name] = doc
        docs[path] = doc
else:
    fail("missing loot dir " + str(ALIAS_DIR))

for rid, doc in pubb_docs.items():
    validate_structure(rid, doc)
for name, doc in alias_docs.items():
    validate_structure("opencase:" + name, doc)

# Retired generated families from the hard cut and from the PL-07 cleanup.
for path in sorted(LT.rglob("*")):
    if path.is_dir() and path.name == "category_counts":
        fail("retired category_counts dir exists: " + path.relative_to(ROOT).as_posix())
for old in ("poor.json", "medium.json", "rich.json", "care_package.json"):
    if (LT / old).exists():
        fail("retired pubb alias still exists: " + old)
if (LT / "tint/food/carepackage").exists():
    fail("retired carepackage tint dir exists: data/pubb/loot_table/tint/food/carepackage")

# JSON reference resolution and reachability graph.
ref_count = 0
graph = defaultdict(set)
for rid, doc in pubb_docs.items():
    for node in walk(doc):
        if node.get("type") != "minecraft:loot_table":
            continue
        target = node.get("value")
        if not isinstance(target, str):
            fail(rid + ": minecraft:loot_table without string value")
            continue
        if target.startswith("pubb:"):
            ref_count += 1
            graph[rid].add(target)
            if target not in pubb_docs:
                fail("dangling reference " + target + " in " + rid)

# Normal tier outer tables.
for tier in TIERS:
    rid = "pubb:tier/" + tier
    pools = pools_of(rid)
    if pools is None:
        fail(rid + ": missing or invalid tier table")
        continue
    if len(pools) != 2:
        fail("tier/" + tier + ": expected 2 pools, got " + str(len(pools)))
        continue
    p0, p1 = pools
    e0 = safe_entries(p0)
    if (not isinstance(p0, dict) or p0.get("rolls") != 1 or len(e0) != 1 or
            not isinstance(e0[0], dict) or e0[0].get("type") != "minecraft:loot_table" or
            e0[0].get("value") != "pubb:offer/" + tier + "/metal" or weight_value(e0[0]) != Fraction(1)):
        fail("tier/" + tier + ": guaranteed metal pool changed")
    if not isinstance(p1, dict) or p1.get("rolls") != DRAWS[tier]:
        fail("tier/" + tier + ": rolls " + repr(p1.get("rolls") if isinstance(p1, dict) else None) + " != " + str(DRAWS[tier]))
    es = safe_entries(p1)
    if len(es) != 9:
        fail("tier/" + tier + ": expected 9 category entries, got " + str(len(es)))
    for index, cat in enumerate(CATS):
        if index >= len(es):
            break
        entry = es[index]
        want_route = "pubb:roll/" + tier + "/" + cat if tier in ("rare", "epic") else "pubb:offer/" + tier + "/" + cat
        if not isinstance(entry, dict) or entry.get("type") != "minecraft:loot_table" or entry.get("value") != want_route:
            fail("tier/" + tier + ": entry " + str(index) + " route " + repr(entry.get("value") if isinstance(entry, dict) else None) + " != " + want_route)
            continue
        if weight_value(entry) != Fraction(OUTER[tier][cat]):
            fail("tier/" + tier + "/" + cat + ": weight " + repr(entry.get("weight")) + " != " + str(OUTER[tier][cat]))
        if any(key in entry for key in ("condition", "modifier")):
            fail("tier/" + tier + "/" + cat + ": unexpected condition/modifier on outer entry")
    if sum(OUTER[tier].values()) != 100:
        fail("OUTER[" + tier + "] does not sum to 100")

# Carepackage outer table: artifact, supplies, metal, each exactly once.
care_pools = pools_of("pubb:tier/carepackage")
if care_pools is None:
    fail("tier/carepackage: missing or invalid tier table")
else:
    want = ["pubb:offer/carepackage/artifact", "pubb:offer/carepackage/supplies", "pubb:offer/carepackage/metal"]
    if len(care_pools) != 3:
        fail("tier/carepackage: expected 3 pools, got " + str(len(care_pools)))
    else:
        for index, cat in enumerate(want):
            pool = care_pools[index]
            es = safe_entries(pool)
            if (not isinstance(pool, dict) or pool.get("rolls") != 1 or len(es) != 1 or
                    not isinstance(es[0], dict) or es[0].get("type") != "minecraft:loot_table" or
                    es[0].get("value") != cat or weight_value(es[0]) != Fraction(1)):
                fail("tier/carepackage pool " + str(index) + ": expected one " + cat + " reference")

# Canonical draw roots and their shape.  The 98% empty bonus pool is intentional.
for tier in TIERS:
    rid = "pubb:draw/" + tier
    pools = pools_of(rid)
    if pools is None:
        fail(rid + ": missing or invalid draw table")
        continue
    if len(pools) != 2:
        fail("draw/" + tier + ": expected 2 pools, got " + str(len(pools)))
        continue
    p0, p1 = pools
    es0, es1 = safe_entries(p0), safe_entries(p1)
    if (not isinstance(p0, dict) or p0.get("rolls") != 1 or len(es0) != 1 or
            not isinstance(es0[0], dict) or es0[0].get("type") != "minecraft:loot_table" or
            es0[0].get("value") != "pubb:tier/" + tier or weight_value(es0[0]) != Fraction(1)):
        fail("draw/" + tier + ": pool 0 must be the single tier/" + tier + " draw")
    if not isinstance(p1, dict) or p1.get("rolls") != 1:
        fail("draw/" + tier + ": pool 1 must roll once")
    if not es1:
        fail("draw/" + tier + ": pool 1 has no entries")
draw_care_pools = pools_of("pubb:draw/carepackage")
if draw_care_pools is None:
    fail("draw/carepackage: missing or invalid draw table")
else:
    es = safe_entries(draw_care_pools[0]) if len(draw_care_pools) == 1 else []
    if (len(draw_care_pools) != 1 or not isinstance(draw_care_pools[0], dict) or
            draw_care_pools[0].get("rolls") != 1 or len(es) != 1 or
            not isinstance(es[0], dict) or es[0].get("type") != "minecraft:loot_table" or
            es[0].get("value") != "pubb:tier/carepackage" or weight_value(es[0]) != Fraction(1)):
        fail("draw/carepackage: expected one pool with one pubb:tier/carepackage reference")

# Rarity upgrade wrappers.
for cat in CATS:
    cases = (
        ("rare", {"pubb:offer/rare/" + cat: Fraction(90), "pubb:offer/epic/" + cat: Fraction(9), "pubb:offer/legendary/" + cat: Fraction(1)}),
        ("epic", {"pubb:offer/epic/" + cat: Fraction(9), "pubb:offer/legendary/" + cat: Fraction(1)}),
    )
    for start, expected in cases:
        rid = "pubb:roll/" + start + "/" + cat
        pools = pools_of(rid)
        if pools is None:
            fail(rid + ": missing or invalid roll wrapper")
            continue
        if len(pools) != 1 or not isinstance(pools[0], dict) or pools[0].get("rolls") != 1:
            fail("roll/" + start + "/" + cat + ": expected one single-roll pool")
            continue
        es = safe_entries(pools[0])
        got = {}
        ok = True
        for entry in es:
            weight = weight_value(entry)
            if not isinstance(entry, dict) or entry.get("type") != "minecraft:loot_table" or weight is None:
                ok = False
                continue
            got[entry.get("value")] = weight
        if not ok or len(es) != len(expected) or got != expected:
            fail("roll/" + start + "/" + cat + ": upgrade ratios changed: " + repr(got))

# 126 five-category carepackage sets: exact names, exact order, exact bulk refs.
CATEGORY_SET_DIR = LT / "offer/carepackage/category_sets"
expected_sets = {"_".join(combo): combo for combo in combinations(CATS, 5)}
if not CATEGORY_SET_DIR.is_dir():
    fail("missing carepackage category_sets dir")
    actual_names = set()
else:
    actual_names = {path.stem for path in CATEGORY_SET_DIR.glob("*.json")}
    missing = sorted(set(expected_sets) - actual_names)
    extra = sorted(actual_names - set(expected_sets))
    if missing:
        fail("carepackage category_sets missing " + str(len(missing)) + ": " + ", ".join(missing[:5]))
    if extra:
        fail("carepackage category_sets unexpected " + str(len(extra)) + ": " + ", ".join(extra[:5]))
for name, combo in expected_sets.items():
    if name not in actual_names:
        continue
    rid = "pubb:offer/carepackage/category_sets/" + name
    pools = pools_of(rid)
    if pools is None:
        fail(rid + ": missing or invalid category_set")
        continue
    if len(pools) != 5:
        fail("category_sets/" + name + ": expected 5 pools, got " + str(len(pools)))
        continue
    for index, cat in enumerate(combo):
        pool = pools[index]
        es = safe_entries(pool)
        want = "pubb:offer/carepackage/bulk/" + cat
        if (not isinstance(pool, dict) or pool.get("rolls") != 1 or len(es) != 1 or
                not isinstance(es[0], dict) or es[0].get("type") != "minecraft:loot_table" or
                es[0].get("value") != want or weight_value(es[0]) != Fraction(1)):
            fail("category_sets/" + name + " pool " + str(index) + ": expected exactly " + want)

# Supplies must reference every category_set exactly once.
supplies_pools = pools_of("pubb:offer/carepackage/supplies")
if supplies_pools is None or len(supplies_pools) != 1:
    fail("offer/carepackage/supplies: expected one pool")
else:
    pool = supplies_pools[0]
    es = safe_entries(pool)
    refs = [entry.get("value") for entry in es if isinstance(entry, dict) and entry.get("type") == "minecraft:loot_table"]
    want = {"pubb:offer/carepackage/category_sets/" + name for name in expected_sets}
    weights_ok = all(weight_value(entry) == Fraction(1) for entry in es)
    if (not isinstance(pool, dict) or pool.get("rolls") != 1 or len(es) != len(expected_sets) or
            len(refs) != len(es) or set(refs) != want or not weights_ok):
        fail("offer/carepackage/supplies: expected exactly 126 category_set references at weight 1")
for cat in CATS:
    if not (LT / "offer/carepackage/bulk" / (cat + ".json")).is_file():
        fail("offer/carepackage/bulk/" + cat + ".json: missing bulk table")

# Opencase compatibility aliases: exact names and exact targets.
if ALIAS_DIR.is_dir():
    actual_alias_names = {path.name for path in ALIAS_DIR.glob("*.json")}
    for name in sorted(set(ALIAS_TARGETS) - actual_alias_names):
        fail("required opencase compatibility alias missing: " + name)
    for name in sorted(actual_alias_names - set(ALIAS_TARGETS)):
        fail("unexpected opencase loot table: " + name)
for name, target in ALIAS_TARGETS.items():
    doc = alias_docs.get(name)
    if doc is None:
        continue
    pools = doc.get("pools") if isinstance(doc, dict) else None
    if not isinstance(pools, list) or len(pools) != 1:
        fail("opencase " + name + ": expected one pool")
        continue
    pool = pools[0]
    es = safe_entries(pool)
    if (not isinstance(pool, dict) or pool.get("rolls") != 1 or len(es) != 1 or
            not isinstance(es[0], dict) or es[0].get("type") != "minecraft:loot_table" or
            es[0].get("value") != target or weight_value(es[0]) != Fraction(1)):
        fail("opencase " + name + ": expected exactly " + target)

# Per-pool empty share.  Each pool is checked on its own; pools are never merged.
normal_pool_count = 0
seen_exemptions = set()
for rid, doc in pubb_docs.items():
    if not isinstance(doc, dict) or not isinstance(doc.get("pools"), list):
        continue
    rel = rid.split(":", 1)[1]
    for pool_index, pool in enumerate(doc["pools"]):
        if not isinstance(pool, dict):
            continue
        entries = safe_entries(pool)
        empties = [entry for entry in entries if isinstance(entry, dict) and entry.get("type") == "minecraft:empty"]
        parts = rel.split("/")
        is_normal_pool = len(parts) == 3 and parts[0] == "offer" and parts[1] in TIERS and parts[2] in CATS
        key = (rel, pool_index)
        expected = None
        if is_normal_pool:
            normal_pool_count += 1
            expected = Fraction(EMPTY_PERCENT, 100)
            if len(empties) != 1:
                fail(rel + " pool " + str(pool_index) + ": expected exactly one explicit empty entry, got " + str(len(empties)))
                if not empties:
                    continue
        elif empties:
            if len(empties) != 1:
                fail(rel + " pool " + str(pool_index) + ": expected exactly one empty entry, got " + str(len(empties)))
            if key not in EMPTY_EXEMPTIONS:
                fail(rel + " pool " + str(pool_index) + ": unexpected empty entry outside normal category offers")
                continue
            expected = EMPTY_EXEMPTIONS[key]
            seen_exemptions.add(key)
        if expected is None or not empties:
            continue
        weights = [weight_value(entry) for entry in entries]
        if any(weight is None for weight in weights):
            continue
        total = sum(weights, Fraction(0))
        empty_total = sum((weight_value(entry) for entry in empties), Fraction(0))
        if total <= 0:
            fail(rel + " pool " + str(pool_index) + ": non-positive total weight")
            continue
        ratio = empty_total / total
        if abs(ratio - expected) > EMPTY_TOLERANCE:
            fail(rel + " pool " + str(pool_index) + ": empty share " + format(float(ratio), ".4%") +
                 " != " + format(float(expected), ".2%") + " (tolerance 0.1pp)")
for key in sorted(set(EMPTY_EXEMPTIONS) - seen_exemptions):
    fail("expected explicit empty exemption missing: " + key[0] + " pool " + str(key[1]))

# Removed ordinary equipment must not appear in normal offers or carepackage bulk.
checked_equipment = 0
for tier in TIERS:
    for path in sorted((LT / "offer" / tier).glob("*.json")):
        checked_equipment += 1
        doc = docs.get(path)
        if doc is None:
            continue
        for node in walk(doc):
            if node.get("type") == "minecraft:item" and isinstance(node.get("name"), str):
                base = node["name"].split(":")[-1]
                if base in REMOVED_EQUIPMENT:
                    fail("removed equipment " + base + " still in offer/" + tier + "/" + path.name)
for path in sorted((LT / "offer/carepackage/bulk").glob("*.json")):
    checked_equipment += 1
    doc = docs.get(path)
    if doc is None:
        continue
    for node in walk(doc):
        if node.get("type") == "minecraft:item" and isinstance(node.get("name"), str):
            base = node["name"].split(":")[-1]
            if base in REMOVED_EQUIPMENT:
                fail("removed equipment " + base + " still in carepackage bulk " + path.name)

# mcfunction loot references.  `loot give @s loot pubb:x` and friends use the
# second literal `loot` directly before the table id.  Macro tails such as
# pubb:artifact/infinite/b$(code) are prefix references and must match >= 1 file.
LOOT_REF = re.compile(r"\bloot\s+(pubb:[a-z0-9_./-]+)", re.IGNORECASE)
mc_roots = set()
explicit_mc_refs = 0
macro_mc_refs = 0
mcfunction_files = 0
for path in sorted(DATA.rglob("*.mcfunction")):
    mcfunction_files += 1
    try:
        text = path.read_text(encoding="utf-8")
    except Exception as exc:
        fail("cannot read mcfunction " + path.relative_to(ROOT).as_posix() + ": " + str(exc))
        continue
    rel_path = path.relative_to(ROOT).as_posix()
    for line_number, line in enumerate(text.splitlines(), 1):
        stripped = line.lstrip()
        if not stripped or stripped.startswith("#"):
            continue
        for match in LOOT_REF.finditer(line):
            rid = match.group(1)
            location = rel_path + ":" + str(line_number)
            if line[match.end():].startswith("$("):
                macro_mc_refs += 1
                matches = [candidate for candidate in pubb_docs if candidate.startswith(rid)]
                if not matches:
                    fail("dangling macro loot reference " + rid + "$(...) at " + location)
                mc_roots.update(matches)
            else:
                explicit_mc_refs += 1
                if rid not in pubb_docs:
                    fail("dangling mcfunction loot reference " + rid + " at " + location)
                mc_roots.add(rid)

# Reachability: mcfunction loot roots plus canonical draw roots.  draw/* are the
# targets of opencase aliases opened by map code, and draw/carepackage is the
# admin airdrop root; they are not necessarily called from an mcfunction.
roots = set(mc_roots)
for tier in TIERS + ("carepackage",):
    roots.add("pubb:draw/" + tier)
seen = set(roots)
queue = deque(sorted(roots))
while queue:
    current = queue.popleft()
    for target in graph.get(current, ()):
        if target in pubb_docs and target not in seen:
            seen.add(target)
            queue.append(target)
unreachable = sorted(set(pubb_docs) - seen)
if unreachable:
    shown = ", ".join(unreachable[:20])
    more = "" if len(unreachable) <= 20 else " ... and " + str(len(unreachable) - 20) + " more"
    fail("unreachable pubb loot tables (" + str(len(unreachable)) + "): " + shown + more)

# Report.
print("PUBB loot check (2026-12-31)")
print("  pubb loot_table JSON: " + str(len(pubb_docs)) + "   opencase aliases: " + str(len(alias_docs)))
print("  pubb JSON references resolved: " + str(ref_count) + "   category_sets kept: " + str(len(actual_names)))
print("  mcfunction files scanned: " + str(mcfunction_files) + "   loot refs: " + str(explicit_mc_refs) +
      " explicit + " + str(macro_mc_refs) + " macro-prefix")
print("  tier draws: " + repr(DRAWS) + "   outer weights match OUTER   upgrade ratios match legacy routing")
print("  normal offer pools at " + str(EMPTY_PERCENT) + "% (each pool checked independently): " + str(normal_pool_count) +
      "   explicit exemptions: " + str(len(EMPTY_EXEMPTIONS)))
print("  reachable pubb tables: " + str(len(seen & set(pubb_docs))) + "/" + str(len(pubb_docs)) +
      "   roots: " + str(len(roots)))
print("  ordinary offer/bulk files scanned for removed equipment: " + str(checked_equipment))
if errors:
    print("FAIL (" + str(len(errors)) + "):")
    for message in errors[:80]:
        print(" - " + message)
    if len(errors) > 80:
        print(" ... " + str(len(errors) - 80) + " more")
    sys.exit(1)
print("OK: structure/reference/outer-model/per-pool-empty/equipment/reachability checks passed.")
