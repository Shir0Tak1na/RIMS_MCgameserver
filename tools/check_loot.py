#!/usr/bin/env python3
"""DRAFT loot checker for the 2026-12-29 slim native model.

Full CL workflow validation is intentionally deferred; this draft guards the new
structure, references, outer weights/rolls, 15% category empty placeholders,
rarity upgrade ratios, hard-cut aliases, and ordinary-pool item removals.
"""
import json, sys
from fractions import Fraction
from pathlib import Path

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent)
DATA = ROOT / "data"
LT = DATA / "pubb/loot_table"
TIERS = ("rare", "epic", "legendary")
CATS = ("weapon", "armor", "tool", "tactic", "material", "block", "food", "ammo", "potion")
OUTER = {
    "rare": {"weapon": 9, "armor": 10, "tool": 16, "tactic": 11, "material": 7, "block": 12, "food": 15, "ammo": 12, "potion": 8},
    "epic": {"weapon": 6, "armor": 13, "tool": 13, "tactic": 16, "material": 10, "block": 10, "food": 9, "ammo": 7, "potion": 16},
    "legendary": {"weapon": 6, "armor": 11, "tool": 9, "tactic": 16, "material": 20, "block": 16, "food": 10, "ammo": 5, "potion": 7},
}
DRAWS = {"rare": 14, "epic": 16, "legendary": 18}
EMPTY_PERCENT = 15
REMOVED_EQUIPMENT = {
    "golden_sword", "golden_spear", "wooden_axe", "wooden_pickaxe", "wooden_shovel", "wooden_hoe",
    "leather_helmet", "leather_chestplate", "leather_leggings",
    "golden_helmet", "golden_chestplate", "golden_leggings", "golden_boots",
}
errors = []

def fail(msg): errors.append(msg)

def load(p):
    return json.loads(p.read_text(encoding="utf-8"))

docs = {}
for base in (LT, DATA / "opencase/loot_table"):
    if not base.is_dir():
        fail("missing loot dir " + str(base)); continue
    for p in sorted(base.rglob("*.json")):
        try: docs[p] = load(p)
        except Exception as e: fail(f"invalid JSON {p.relative_to(ROOT)}: {e}")

def walk(x):
    if isinstance(x, dict):
        yield x
        for v in x.values(): yield from walk(v)
    elif isinstance(x, list):
        for v in x: yield from walk(v)

# Hard-cut retired generated resource families.
for p in sorted(LT.rglob("*")):
    if p.is_dir() and p.name == "category_counts": fail("retired category_counts dir exists: " + str(p.relative_to(ROOT)))
for old in ("poor.json", "medium.json", "rich.json", "care_package.json"):
    if (LT / old).exists(): fail("retired pubb alias still exists: " + old)
for old in ("poor", "medium", "rich"):
    p = DATA / "opencase/loot_table" / (old + ".json")
    if not p.is_file(): fail("required opencase compatibility alias missing: " + str(p))
sets = list((LT / "offer/carepackage/category_sets").glob("*.json"))
if len(sets) != 126: fail(f"carepackage category_sets expected 126, got {len(sets)}")

# Recursive loot-table reference resolution.
ref_count = 0
for p, doc in docs.items():
    for node in walk(doc):
        if node.get("type") == "minecraft:loot_table" and isinstance(node.get("value"), str):
            rid = node["value"]
            if rid.startswith("pubb:"):
                ref_count += 1
                target = LT / (rid.split(":", 1)[1] + ".json")
                if not target.is_file(): fail(f"dangling reference {rid} in {p.relative_to(ROOT)}")

# Outer tier tables: guaranteed metal pool unchanged; category pool is a single
# fixed-roll weighted pool with nine direct category routes.
for tier in TIERS:
    d = docs.get(LT / "tier" / (tier + ".json"))
    if not isinstance(d, dict): continue
    pools = d.get("pools", [])
    if len(pools) != 2: fail(f"tier/{tier}: expected 2 pools"); continue
    p0, p1 = pools
    if p0.get("rolls") != 1 or [e.get("value") for e in p0.get("entries", [])] != ["pubb:offer/" + tier + "/metal"]:
        fail(f"tier/{tier}: guaranteed metal pool changed")
    if p1.get("rolls") != DRAWS[tier]: fail(f"tier/{tier}: rolls {p1.get('rolls')} != {DRAWS[tier]}")
    es = p1.get("entries", [])
    if len(es) != 9: fail(f"tier/{tier}: expected 9 category entries, got {len(es)}")
    for i, cat in enumerate(CATS):
        if i >= len(es): break
        e = es[i]
        want_route = "pubb:roll/" + tier + "/" + cat if tier in ("rare", "epic") else "pubb:offer/" + tier + "/" + cat
        if e.get("value") != want_route: fail(f"tier/{tier}: entry {i} route {e.get('value')} != {want_route}")
        if e.get("weight") != OUTER[tier][cat]: fail(f"tier/{tier}/{cat}: weight {e.get('weight')} != {OUTER[tier][cat]}")
        if any(k in e for k in ("condition", "modifier")): fail(f"tier/{tier}/{cat}: unexpected condition/modifier on outer entry")

# Rarity upgrade wrappers retained.
for cat in CATS:
    r = docs.get(LT / "roll/rare" / (cat + ".json"))
    e = docs.get(LT / "roll/epic" / (cat + ".json"))
    if r:
        w = {x["value"]: Fraction(x.get("weight", 1)) for x in r["pools"][0]["entries"]}
        if w != {"pubb:offer/rare/" + cat: Fraction(90), "pubb:offer/epic/" + cat: Fraction(9), "pubb:offer/legendary/" + cat: Fraction(1)}:
            fail(f"roll/rare/{cat}: upgrade ratios changed: {w}")
    if e:
        w = {x["value"]: Fraction(x.get("weight", 1)) for x in e["pools"][0]["entries"]}
        # generated entries are integer-normalized (gcd 10): 9:1 == 90:10
        if w != {"pubb:offer/epic/" + cat: Fraction(9), "pubb:offer/legendary/" + cat: Fraction(1)}:
            fail(f"roll/epic/{cat}: upgrade ratios changed: {w}")

# Normal tier category offers: every tier has explicit empty at 15% of total weight.
empty_stats = {}
for tier in TIERS:
    for cat in CATS:
        p = LT / "offer" / tier / (cat + ".json")
        d = docs.get(p)
        if d is None: continue
        entries = [e for pool in d.get("pools", []) for e in pool.get("entries", [])]
        total = sum(Fraction(str(e.get("weight", 1))) for e in entries)
        empty = sum(Fraction(str(e.get("weight", 1))) for e in entries if e.get("type") == "minecraft:empty")
        if not entries or empty == 0: fail(f"offer/{tier}/{cat}: no explicit empty entry"); continue
        ratio = empty / total
        empty_stats[f"{tier}/{cat}"] = float(ratio)
        if abs(ratio - Fraction(EMPTY_PERCENT, 100)) > Fraction(1, 1000):
            fail(f"offer/{tier}/{cat}: empty share {float(ratio):.4%} != {EMPTY_PERCENT}% (draft tolerance 0.1pp)")
    # outer weight rows must be normalized percentages
    if sum(OUTER[tier].values()) != 100: fail(f"OUTER[{tier}] does not sum to 100")

# Removed ordinary equipment must not appear in normal tier offers or carepackage bulk pools.
checked = 0
for tier in TIERS:
    for p in (LT / "offer" / tier).glob("*.json"):
        checked += 1
        for node in walk(docs[p]):
            if node.get("type") == "minecraft:item" and isinstance(node.get("name"), str):
                base = node["name"].split(":")[-1]
                if base in REMOVED_EQUIPMENT: fail(f"removed equipment {base} still in offer/{tier}/{p.name}")
for p in (LT / "offer/carepackage/bulk").glob("*.json"):
    checked += 1
    for node in walk(docs[p]):
        if node.get("type") == "minecraft:item" and isinstance(node.get("name"), str):
            base = node["name"].split(":")[-1]
            if base in REMOVED_EQUIPMENT: fail(f"removed equipment {base} still in carepackage bulk {p.name}")

# Report counts.
def count(rel): return len(list((LT / rel).rglob("*.json")))
print("DRAFT loot check (2026-12-29)")
print(f"  pubb loot_table JSON: {count('.')}   opencase aliases: {len(list((DATA / 'opencase/loot_table').glob('*.json')))}")
print(f"  category_counts retired: {count('offer/rare/category_counts') + count('offer/epic/category_counts') + count('offer/legendary/category_counts')}")
print(f"  carepackage category_sets kept: {len(sets)}   refs resolved: {ref_count}")
print(f"  tier draws: {DRAWS}   outer weights match OUTER   upgrade ratios match legacy routing")
print(f"  normal offer empty check: {len(empty_stats)} pools at {EMPTY_PERCENT}% (draft tolerance 0.1pp)")
print(f"  ordinary offer/bulk files scanned for removed equipment: {checked}")
if errors:
    print(f"FAIL ({len(errors)}):")
    for e in errors[:80]: print(" -", e)
    if len(errors) > 80: print(f" ... {len(errors)-80} more")
    sys.exit(1)
print("OK (draft): structure/reference/outer-model/empty/equipment-removal checks passed.")
