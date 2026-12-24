#!/usr/bin/env python3
"""PUBB loot semantic checks, beyond JSON syntax: source sync, graph, stamps, rates and gifts."""
from collections import defaultdict
from fractions import Fraction
from itertools import combinations
from pathlib import Path
import json, math, sys
import build_loot as bl

REPO = Path(__file__).resolve().parents[1]
DATA = REPO / "data"
SRC = REPO / "loot_source/pubb"
LT = DATA / "pubb/loot_table"
ERRS = []
STATS = {}

def load(p):
    return json.loads(Path(p).read_text(encoding="utf-8"))

def fail(msg):
    ERRS.append(str(msg))

def short(s):
    return s.split(":", 1)[-1] if isinstance(s, str) else s

def mods(e):
    m = e.get("modifier", e.get("functions", []))
    return m if isinstance(m, list) else [m]

def components(e):
    out = {}
    for m in mods(e):
        if short(m.get("type", m.get("function"))) == "set_components":
            out.update(m.get("components", {}))
    return out

def lore_lines(e):
    c = components(e)
    v = c.get("minecraft:lore", c.get("lore", []))
    if isinstance(v, dict): v = [v]
    if isinstance(v, str): v = [{"text": v}]
    return v if isinstance(v, list) else []

def stamp_line(rarity, cat):
    """Two independent text lines: bold rarity, then non-bold category with its own color."""
    c = CATS[cat]
    out = []
    if rarity is not None:
        r = RARE[rarity]
        out.append({"text": r["english"] + " | " + r["chinese"], "color": r["color"], "bold": True, "italic": False})
    out.append({"text": c["english"] + " | " + c["chinese"], "color": c.get("color", "#AAAAAA"), "bold": False, "italic": False})
    return out

def check_stamp(e, allowed, where):
    lines = lore_lines(e)
    # A sequence is either one category-only line (no rarity) or rarity followed by category.
    hits = []
    for seq in allowed:
        count = sum(lines[i:i + len(seq)] == seq for i in range(len(lines) - len(seq) + 1))
        if count: hits.append((seq, count))
    if len(hits) != 1 or hits[0][1] != 1:
        fail(where + ": expected exactly one stamp sequence " + repr(allowed) + ", got " + repr(lines[-8:])[:360])
    seq = hits[0][0]
    stamped = [i for i, x in enumerate(lines) if any(x == s for s in ALL_STAMP_LINES)]
    start = next(i for i in range(len(lines)) if lines[i:i + len(seq)] == seq)
    if stamped != list(range(start, start + len(seq))): fail(where + ": stray or duplicate tooltip stamp lines")
    if len(seq) == 2 and seq[0].get("bold") is not True: fail(where + ": rarity line must be bold")
    if seq[-1].get("bold") is not False: fail(where + ": category line must not be bold")

def check_source_and_files():
    exp = bl.build_expected()
    act = bl.owned_actual()
    diff = sorted([k for k in exp if k not in act] + [k for k in act if k not in exp] + [k for k in exp if k in act and exp[k] != act[k]])
    for k in diff[:20]: fail("generated file out of sync with source: " + k)
    if len(diff) > 20: fail("... " + str(len(diff) - 20) + " more out-of-sync files")
    stale = []
    for p in bl.LEGACY_PATHS:
        if p.exists() and p not in bl.ALIASES and p != DATA / "opencase/loot_table": stale.append(p.relative_to(DATA).as_posix())
    for s in stale[:20]: fail("legacy file should not exist: " + s)
    STATS["owned_generated"] = len(act)
    return exp, act

def check_graph():
    tables = {}
    for p in sorted(DATA.glob("*/loot_table/**/*.json")):
        rel = p.relative_to(DATA).parts
        i = rel.index("loot_table")
        ns = rel[0]
        tid = ns + ":" + "/".join(rel[i + 1:-1] + (p.stem,))
        if tid in tables: fail("duplicate loot table id " + tid)
        try:
            tables[tid] = load(p)
        except Exception as ex:
            fail("invalid JSON " + str(p) + ": " + str(ex))
    def refs(v):
        if isinstance(v, dict):
            if short(v.get("type")) == "loot_table" and isinstance(v.get("value"), str): yield v["value"]
            for k, x in v.items():
                if k == "loot_table" and isinstance(x, str): yield x
                else: yield from refs(x)
        elif isinstance(v, list):
            for x in v: yield from refs(x)
    adj = defaultdict(set); raw_edges = 0
    for tid, obj in tables.items():
        for r in refs(obj):
            raw_edges += 1
            ns = r.split(":", 1)[0]
            if ns == "minecraft": continue
            if r not in tables: fail("dangling loot_table reference " + tid + " -> " + r)
            else: adj[tid].add(r)
    state = {}; depth = {}; cycles = set()
    def dfs(n):
        state[n] = 1
        best = 1
        for v in sorted(adj[n]):
            if state.get(v) == 1: cycles.add(n + " -> " + v)
            elif not state.get(v):
                dfs(v); best = max(best, 1 + depth.get(v, 1))
            elif v in depth: best = max(best, 1 + depth[v])
        state[n] = 2; depth[n] = best
    for n in sorted(tables):
        if not state.get(n): dfs(n)
    for c in sorted(cycles): fail("loot_table cycle: " + c)
    STATS["tables"] = len(tables); STATS["refs"] = raw_edges; STATS["graph_edges"] = sum(len(v) for v in adj.values())
    STATS["max_depth"] = max(depth.values()) if depth and not cycles else None
    STATS["inbound0"] = sum(1 for n in tables if all(n not in adj[s] for s in tables))

def check_offers():
    offer_root = LT / "offer"
    n = 0
    for p in sorted(offer_root.rglob("*.json")):
        rel = p.relative_to(offer_root).with_suffix("").as_posix()
        parts = rel.split("/")
        if len(parts) != 2: fail("offer path must be tier/category: " + rel); continue
        tier, cat = parts
        if tier not in ("rare", "epic", "legendary", "carepackage") or cat not in CATS:
            fail("unknown offer path: " + rel); continue
        o = load(p)
        if len(o.get("pools", [])) != 1: fail("offer " + rel + " must have one pool"); continue
        for e in o["pools"][0].get("entries", []):
            n += 1; where = rel + " " + str(e.get("name", e.get("value", "?")))
            typ = short(e.get("type"))
            if typ == "item":
                if cat == "artifact":
                    allowed = [stamp_line("artifact", "artifact")]
                    if tier == "carepackage": allowed.append(stamp_line("legacy", "artifact"))
                elif tier == "carepackage": allowed = [stamp_line(None, cat)]
                else: allowed = [stamp_line(tier, cat)]
                check_stamp(e, allowed, where)
                cd = components(e).get("minecraft:custom_data", {})
                if isinstance(cd, dict) and tier != "carepackage":
                    if "rims_tint" in cd or "rims_food" in cd: fail("old inline tinted variant remains in ordinary offer: " + where)
            elif typ == "loot_table":
                if tier == "carepackage" or not str(e.get("value", "")).startswith("pubb:tint/"):
                    fail("offer must reference tint recipe only outside carepackage: " + where + " -> " + str(e.get("value")))
            else: fail("unexpected offer entry type " + str(typ) + " in " + where)
    STATS["offer_entries_checked"] = n

def check_tints():
    recipes = RECIPES
    actual = {p.relative_to(LT / "tint").with_suffix("").as_posix() for p in (LT / "tint").rglob("*.json")}
    expected = {r["id"] for r in recipes}
    for k in sorted(expected - actual)[:10]: fail("missing tint table " + k)
    for k in sorted(actual - expected)[:10]: fail("orphan tint table " + k)
    for rec in recipes:
        p = LT / "tint" / (rec["id"] + ".json"); where = "tint " + rec["id"]
        if not p.exists(): continue
        t = load(p); fam = rec["family"]; base = rec["base"]; tier = rec["tier"]
        cat = "material" if fam == "material" else "food"
        pools = t.get("pools", [])
        if len(pools) != 1: fail(where + ": must have one pool"); continue
        rolls = pools[0].get("rolls")
        want_rolls = {"type": "minecraft:uniform", "min": rec["min"], "max": rec["max"]}
        if rolls != want_rolls: fail(where + ": rolls differ from source " + repr(want_rolls))
        group = TINT["materials" if fam == "material" else "foods"]
        if base not in group: fail(where + ": base missing from tint.json"); continue
        variants = list(group[base]["variants"].values())
        orig = bl.stamp(rec["original"], tier, cat, RARE, CATS); orig["weight"] = 9 if fam == "material" else 27
        want = [orig]
        for sid in variants:
            v = bl.stamp(bl.read_stock(sid), tier, cat, RARE, CATS); v["weight"] = 1; want.append(v)
        es = pools[0].get("entries", [])
        if es != want: fail(where + ": entries differ from original + explicit tinted variants")
        weights = [e.get("weight", 1) for e in es]
        total = sum(weights); vsum = sum(weights[1:]) if len(weights) > 1 else 0
        if total <= 0 or Fraction(vsum, total) != Fraction(1, 10): fail(where + ": tint probability is not 1/10")
        if len(set(weights[1:])) > 1: fail(where + ": tint variants are not equiprobable")
        for e in es: check_stamp(e, [stamp_line(tier, cat)], where)
        if len(weights) != 1 + len(variants): fail(where + ": variant count mismatch")
    STATS["tint_recipes"] = len(recipes)

def check_draws():
    den = UPGRADE["promote_denominator"]; order = ["rare", "epic", "legendary"]
    if UPGRADE.get("promote_numerator", 1) != 1: fail("promotion numerator is no longer 1; checker formula must be reviewed")
    # Raw tier/* stays promotion-free. draw/rare and draw/epic are complete rewards with the same
    # rolls/category weights as the raw tier, but each category entry asks the roll router for its final tier.
    routed_starts = order[:-1]
    for start in routed_starts:
        raw = load(LT / "tier" / (start + ".json")); rp = raw.get("pools", [])
        d = load(LT / "draw" / (start + ".json")); dp = d.get("pools", [])
        if len(rp) != 1: fail("tier " + start + ": expected one pool"); continue
        if len(dp) != 1 or dp[0].get("rolls") != rp[0].get("rolls"): fail("draw " + start + ": must keep the raw tier rolls in one pool"); continue
        want = {}
        for e in rp[0].get("entries", []):
            if short(e.get("type")) == "empty": key = "EMPTY"; want[key] = e.get("weight", 1)
            else:
                v = e.get("value", ""); prefix = "pubb:offer/" + start + "/"
                if short(e.get("type")) != "loot_table" or not v.startswith(prefix): fail("draw " + start + ": raw tier category entry is unexpected: " + repr(e)); continue
                key = "pubb:roll/" + start + "/" + v[len(prefix):]; want[key] = e.get("weight", 1)
        got = {}
        for e in dp[0].get("entries", []):
            if short(e.get("type")) == "empty": key = "EMPTY"
            elif short(e.get("type")) == "loot_table": key = e.get("value")
            else: fail("draw " + start + ": unexpected entry type " + repr(e.get("type"))); continue
            if key in got: fail("draw " + start + ": duplicate entry " + repr(key))
            got[key] = e.get("weight", 1)
        if got != want: fail("draw " + start + ": rolls/category weights or route refs differ from the starting tier: " + repr(got)[:500])
        # Every one-roll route belongs to the same category; only higher/equal tiers are reachable.
        seen_routes = set()
        for key in want:
            if not key.startswith("pubb:roll/"): continue
            rel = key.split("pubb:roll/", 1)[1]; seen_routes.add(rel)
            parts = rel.split("/")
            if len(parts) != 2 or parts[0] != start: fail("draw " + start + ": bad route id " + key); continue
            route_path = LT / "roll" / (rel + ".json")
            if not route_path.exists(): fail("missing roll route " + rel); continue
            r = load(route_path); rps = r.get("pools", [])
            if len(rps) != 1 or rps[0].get("rolls") != 1: fail("roll " + rel + ": must be exactly one roll"); continue
            cat = parts[1]; i = order.index(start); cur = Fraction(1); probs = {}
            for k in order[i:]:
                if k != "legendary": probs["pubb:offer/" + k + "/" + cat] = cur * Fraction(den - 1, den); cur *= Fraction(1, den)
                else: probs["pubb:offer/" + k + "/" + cat] = cur
            gotw = {}
            for e in rps[0].get("entries", []):
                if short(e.get("type")) != "loot_table": fail("roll " + rel + ": entries must reference same-category offers"); continue
                v = e.get("value")
                if not str(v).startswith("pubb:offer/") or not str(v).endswith("/" + cat): fail("roll " + rel + ": crosses category or leaves offers: " + repr(v))
                if v in gotw: fail("roll " + rel + ": duplicate offer ref " + repr(v))
                gotw[v] = e.get("weight", 1)
            total = sum(gotw.values()) if gotw else 0
            if total <= 0 or set(gotw) != set(probs) or any(Fraction(gotw[k], total) != p for k, p in probs.items()): fail("roll " + rel + ": tier promotion probabilities wrong")
            # Expected path shape rules out other starts/chain lengths; assert the only extra chain is rare→epic→legendary.
            if start not in ("rare", "epic") or (start == "rare" and len(probs) != 3) or (start == "epic" and len(probs) != 2): fail("roll " + rel + ": wrong promotion chain")
        actual_routes = {p.relative_to(LT / "roll").with_suffix("").as_posix() for p in (LT / "roll").glob("*/*.json")} if (LT / "roll").exists() else set()
        expected_for_start = {x for x in actual_routes if x.split("/", 1)[0] == start}
        if seen_routes != expected_for_start: fail("roll/" + start + ": route files do not match draw categories: " + repr(sorted(expected_for_start ^ seen_routes))[:500])
    # No-promotion starts stay direct pointers (one complete reward from raw tier), carepackage never promotes.
    for start in ("legendary", "carepackage"):
        d = load(LT / "draw" / (start + ".json")); ps = d.get("pools", [])
        if len(ps) != 1 or ps[0].get("rolls") != 1: fail("draw " + start + ": must pass directly to raw tier with one roll, no promotion"); continue
        es = ps[0].get("entries", [])
        if len(es) != 1 or es[0].get("type") != "minecraft:loot_table" or es[0].get("value") != "pubb:tier/" + start or es[0].get("weight", 1) != 1: fail("draw " + start + ": must pass directly to raw tier with one roll, no promotion")
    all_routes = {p.relative_to(LT / "roll").with_suffix("").as_posix() for p in (LT / "roll").glob("*/*.json")} if (LT / "roll").exists() else set()
    if len(all_routes) != 20 or any(len(x.split("/")) != 2 or x.split("/")[0] not in routed_starts for x in all_routes): fail("roll routes must be exactly rare/epic × categories")
    # The old entity-tag promotion path would apply a second, whole-box promotion: it must be gone and not called.
    fnroot = DATA / "pubb/function/loot"
    for nm in ("promote_rare.mcfunction", "promote_epic.mcfunction"):
        if (fnroot / nm).exists(): fail("stale whole-box promotion command still exists: " + nm)
    for fn in ("place", "fallback", "test"):
        txt = (fnroot / (fn + ".mcfunction")).read_text(encoding="utf-8")
        if "promote_" in txt: fail(fn + ": still calls a whole-box promotion command")
        if "pubb:tier/" in txt: fail(fn + ": must attach draw/* (or raw tier only for deliberate non-promoting consumers), not raw tier in a PUBB box")
        for start in order:
            if "LootTable:\"pubb:draw/" + start + "\"" not in txt: fail(fn + ": missing LootTable pubb:draw/" + start)
    cp = (fnroot / "carepackage/place.mcfunction").read_text(encoding="utf-8")
    if "LootTable:\"pubb:draw/carepackage\"" not in cp: fail("carepackage placement must keep attaching pubb:draw/carepackage")
    STATS["draw_gates"] = 4; STATS["roll_routes"] = len(all_routes)

def check_gifts():
    cfg = GIFT["carepackage"] if isinstance(GIFT, dict) and "carepackage" in GIFT else None
    if not isinstance(cfg, dict): fail("gift.json missing carepackage object"); return
    fams = cfg.get("families", []); fids = [f.get("id") for f in fams]
    if len(fids) != len(set(fids)) or not fids: fail("gift family ids must be unique and nonempty")
    fmap = {f["id"]: f for f in fams}; kw = {int(k): v for k, v in cfg.get("kind_count_weights", {}).items()}
    if not kw or any(not isinstance(v, (int, float)) or v <= 0 for v in kw.values()): fail("gift kind_count_weights invalid")
    if any(not isinstance(f.get("weight"), (int, float)) or f["weight"] <= 0 for f in fams): fail("gift family weight must be positive")
    allvar = set()
    for group in (TINT["materials"], TINT["foods"]):
        for family in group.values():
            for vid in family["variants"].values(): allvar.add(vid)
    sets = {}; leaf_entries = {}
    for f in fams:
        fid = f["id"]; group = TINT.get("materials" if f.get("group") == "materials" else "foods", {})
        ids = [v["variants"][f["kind"]] for v in group.values() if f.get("kind") in v.get("variants", {})]
        sets[fid] = set(ids)
        if not ids or len(ids) != len(set(ids)): fail("gift family " + fid + ": variants empty or repeated")
        p = LT / "gift/carepackage" / (fid + ".json")
        if not p.exists(): fail("missing gift family leaf " + fid); continue
        t = load(p); pools = t.get("pools", [])
        if len(pools) != 1 or pools[0].get("rolls") != 1: fail("gift leaf " + fid + ": must have one pool one roll"); continue
        es = pools[0].get("entries", []); want = []
        for sid in ids:
            e = bl.stamp(bl.read_stock(sid), None, f["category"], RARE, CATS); e["weight"] = 1
            e = dict(e); e["modifier"] = list(mods(e)) + [{"type": "minecraft:set_count", "count": cfg.get("pieces_per_kind")}]
            want.append(e)
        if es != want: fail("gift leaf " + fid + ": entries, count or category-only stamp differ from source")
        for e in es:
            check_stamp(e, [stamp_line(None, f["category"])], "gift leaf " + fid)
            sc = next((m for m in mods(e) if short(m.get("type")) == "set_count"), None)
            if not sc or sc.get("count") != cfg.get("pieces_per_kind"): fail("gift leaf " + fid + ": set_count not uniform config")
            if e.get("weight") != 1: fail("gift leaf " + fid + ": entry weight must be one so variants remain uniform")
        leaf_entries[fid] = es
    seen = set()
    for a in fids:
        for b in fids:
            if a < b and sets.get(a, set()) & sets.get(b, set()): fail("gift families overlap: " + a + " / " + b)
    if set().union(*sets.values()) != allvar or sum(len(s) for s in sets.values()) != len(allvar): fail("gift families must partition all tint variants without repeats")
    combos = []; probs = {}
    for k, w in sorted(kw.items()):
        cs = list(combinations(fids, k)); prods = [math.prod(fmap[f]["weight"] for f in c) for c in cs]; tot = sum(prods)
        if not cs or tot <= 0: fail("gift combinations invalid for k=" + str(k)); continue
        for i, c in enumerate(cs):
            combos.append(c); probs["pubb:gift/carepackage/" + "__".join(c)] = Fraction(w, 1) * prods[i] / tot
            probs["pubb:gift/carepackage/" + "__".join(c)] /= sum(kw.values())
            p = LT / "gift/carepackage" / ("__".join(c) + ".json")
            if not p.exists(): fail("missing gift combination " + p.name); continue
            t = load(p); want = {"type": "minecraft:generic", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:loot_table", "value": "pubb:gift/carepackage/" + f, "weight": 1}]} for f in c]}
            if t != want: fail("gift combination differs: " + p.name)
    gotfiles = {p.stem for p in (LT / "gift/carepackage").glob("*.json")}
    wantfiles = set(fids) | {"__".join(c) for c in combos}
    if gotfiles != wantfiles: fail("gift files mismatch: missing " + str(sorted(wantfiles - gotfiles))[:300] + " extra " + str(sorted(gotfiles - wantfiles))[:300])
    if len(set(combos)) != len(combos): fail("duplicate gift combinations")
    top = load(LT / "gift/carepackage.json"); tp = top.get("pools", [])
    if len(tp) != 1 or tp[0].get("rolls") != 1: fail("gift top must have one pool one roll"); return
    te = tp[0].get("entries", []); aw = {}
    for e in te:
        vv = e.get("value")
        if vv in aw or short(e.get("type")) != "loot_table": fail("gift top ref duplicate or invalid: " + str(vv))
        aw[vv] = e.get("weight", 1)
    tw = sum(aw.values()); total_k = Fraction(sum(kw.values()), 1)
    if set(aw) != set(probs): fail("gift top refs do not equal all allowed combinations")
    for k, p in probs.items():
        if k not in aw or aw[k] <= 0 or Fraction(aw[k], tw) != p: fail("gift top probability wrong for " + k)
    for k, w in kw.items():
        s = sum(v for key, v in aw.items() if len(key.rsplit("/", 1)[-1].split("__")) == k)
        if Fraction(s, tw) != Fraction(w, 1) / total_k: fail("gift kind-count probability wrong for k=" + str(k) + ": got " + str(Fraction(s, tw)))
    STATS["gift_variants"] = len(allvar); STATS["gift_families"] = len(fids); STATS["gift_combinations"] = len(combos); STATS["gift_entries_checked"] = sum(len(v) for v in leaf_entries.values())

def check_capacity():
    # Strict-worst-case warning, not an acceptance gate: positive-probability repeated rolls can need more than 27 slots.
    one = {"mushroom_stew", "beetroot_soup", "rabbit_stew", "suspicious_stew"}
    def entry_limit(e):
        sc = components(e).get("minecraft:max_stack_size")
        if isinstance(sc, int): return sc
        return 1 if short(e.get("name")) in one else 64
    recs = {r["id"]: r for r in RECIPES}
    for tier in ("rare", "epic", "legendary", "carepackage"):
        t = load(LT / "tier" / (tier + ".json")); pool = t["pools"][0]; rolls = pool["rolls"]
        best = (0, None)
        offer_refs = []
        for op in (LT / "offer" / tier).glob("*.json"):
            for opool in load(op).get("pools", []):
                for e in opool.get("entries", []):
                    if short(e.get("type")) == "loot_table" and str(e.get("value", "")).startswith("pubb:tint/"):
                        offer_refs.append(e["value"])
        for ref in offer_refs:
            rid = ref.split(":", 1)[1][len("tint/"):]; r = recs.get(rid)
            if not r: continue
            tt = load(LT / "tint" / (rid + ".json")); es = tt["pools"][0]["entries"]
            if any(entry_limit(x) == 1 for x in es):
                if r["max"] > best[0]: best = (r["max"], rid)
        gift_max = int(max(kw for kw in GIFT["carepackage"]["kind_count_weights"])) * 2
        guaranteed_possible = rolls * best[0]
        if guaranteed_possible > 27:
            msg = "容量 WARN: " + tier + " 有正概率出现 " + str(guaranteed_possible) + " 个不可堆叠食物所需槽位（全 " + str(rolls) + " 抽均取 " + best[1] + "，每次最大 " + str(best[0]) + " 件），超过27格；这不是确定性必然溢出。另 gift 最坏最多 " + str(gift_max) + " 个槽位。"
            STATS.setdefault("capacity_warnings", []).append(msg)
        STATS["capacity_" + tier] = {"rolls": rolls, "worst_unstackable_recipe": best[1], "worst_unstackable_slots_possible": guaranteed_possible}
    # Gift alone worst-case stack footprint: a max_stack_size=1 variant selected and rolled count=max gives 2 stacks per family.
    gift_best = 0
    for p in (LT / "gift/carepackage").glob("*.json"):
        tt = load(p); pools = tt.get("pools", [])
        if len(pools) == 1 and all(e.get("type") == "minecraft:item" for e in pools[0].get("entries", [])):
            lims = [entry_limit(e) for e in pools[0]["entries"]]
            if any(x == 1 for x in lims): gift_best = max(gift_best, int(GIFT["carepackage"]["pieces_per_kind"]["max"]) * 1)
    STATS["gift_worst_slot_upper"] = gift_best * max(int(k) for k in GIFT["carepackage"]["kind_count_weights"])

RARE = load(SRC / "rarity.json"); CATS = load(SRC / "categories.json"); TINT = load(SRC / "tint.json")
RECIPES = load(SRC / "recipes.json")["recipes"]; UPGRADE = load(SRC / "upgrade.json"); GIFT = load(SRC / "gift.json")
ALL_STAMPS = [stamp_line(r, c) for r in [None] + list(RARE) for c in CATS]
ALL_STAMP_LINES = [line for seq in ALL_STAMPS for line in seq]

check_source_and_files(); check_graph(); check_offers(); check_tints(); check_draws(); check_gifts(); check_capacity()
for w in STATS.get("capacity_warnings", []): print(w)
if ERRS:
    for e in ERRS[:80]: print("FAIL:", e)
    print("loot semantic checks FAILED:", len(ERRS), "errors")
    sys.exit(1)
print("loot semantic checks OK:", json.dumps(STATS, ensure_ascii=False, separators=(",", ":")))
