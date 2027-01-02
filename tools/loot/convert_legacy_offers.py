#!/usr/bin/env python3
"""Convert the frozen legacy loot_source/pubb/offers tree into RIMS loot pools v2.

Reads `<source>/<tier>/<category>.json`, merges ammo into material, folds
`recipe` entries into item + count, maps legacy modifiers onto RIMS modifiers
(enchant_randomly / set_enchantments / set_damage / set_components-lore) and
scales weights into the contract's 1..1000000 range per pool.

Usage: python convert_legacy_offers.py --source <loot_source/pubb/offers> --out <dir>
"""
import argparse, json, glob, os, math, collections

parser_args = argparse.ArgumentParser()
parser_args.add_argument('--source', required=True)
parser_args.add_argument('--out', required=True)
args = parser_args.parse_args()
SRC = os.path.join(args.source)
OUT = os.path.join(args.out)
TIERS = ['rare', 'epic', 'legendary', 'carepackage']
CATS = ['weapon','armor','tool','tactic','material','block','food','potion','artifact']
MAXW = 1_000_000
TAG_MAP = {
    '#rims:sword': '#rims:weapon',
    '#rims:melee_spear': '#rims:weapon',
    '#rims:shield': '#rims:armor',
}
KNOWN_TAGS = {'#rims:weapon','#rims:pickaxe','#rims:shovel','#rims:hoe','#rims:axe','#rims:bow','#rims:crossbow','#rims:trident','#rims:mace','#rims:armor','#rims:helmet','#rims:boots','#rims:fishing_rod','#rims:curse'}

stats = collections.Counter()
unmapped = collections.Counter()
examples = {}
tag_misses = collections.Counter()

def text_of(lore):
    out = []
    for line in lore or []:
        out.append(line.get('text','') if isinstance(line, dict) else str(line))
    return out

def convert_modifier(m):
    t = m.get('type','')
    if t == 'minecraft:set_count':
        c = m.get('count') or {}
        lo = int(c.get('min',1)); hi = int(c.get('max',lo))
        stats['count'] += 1
        return ('count', [lo,hi])
    if t == 'minecraft:set_damage':
        d = m.get('damage') or {}
        lo = float(d.get('min',0.0)); hi = float(d.get('max',lo))
        stats['set_damage'] += 1
        return ('modifier', {'type':'set_damage','range':[lo,hi]})
    if t == 'minecraft:set_enchantments' or t == 'set_enchantments':
        ench = m.get('enchantments') or {}
        stats['set_enchantments'] += 1
        for e in ench:
            if 'curse' in e: stats['explicit_curse'] += 1
        return ('modifier', {'type':'set_enchantments','enchantments':ench})
    if t == 'minecraft:enchant_randomly':
        tag = m.get('options')
        if isinstance(tag, list): tag = tag[0] if tag else None
        mapped = TAG_MAP.get(tag, tag)
        if mapped not in KNOWN_TAGS:
            tag_misses[tag] += 1
            stats['enchant_randomly_tag_missing'] += 1
            unmapped['enchant_randomly:' + str(tag)] += 1
            examples.setdefault('enchant_randomly:'+str(tag), m)
            return None
        stats['enchant_randomly'] += 1
        lv = m.get('levels') or {}
        lo = int(lv.get('min',1)); hi = int(lv.get('max',lo))
        return ('modifier', {'type':'enchant_randomly','group':mapped,'levels':[lo,hi]})
    if t == 'minecraft:set_components':
        comps = m.get('components') or {}
        lore = comps.get('minecraft:lore') or comps.get('lore')
        if lore is not None:
            stats['set_components_lore'] += 1
            return ('modifier', {'type':'set_components','lore':text_of(lore)})
        for k in comps:
            unmapped['component:' + k] += 1
            examples.setdefault('component:'+k, comps[k])
        stats['set_components_unsupported'] += 1
        return None
    unmapped[t or '<none>'] += 1
    examples.setdefault(t, m)
    stats['unsupported:' + (t or '<none>')] += 1
    return None

def scale(entries):
    mx = max(e['weight'] for e in entries)
    s = max(1, math.ceil(mx / MAXW))
    for e in entries:
        e['weight'] = max(1, round(e['weight'] / s))
    return s

os.makedirs(OUT, exist_ok=True)
rows = []
for tier in TIERS:
    merged = collections.OrderedDict((c, []) for c in CATS)
    for cat in ['weapon','armor','tool','tactic','material','ammo','block','food','potion','artifact']:
        p = os.path.join(SRC, tier, cat + '.json')
        if not os.path.exists(p): continue
        d = json.load(open(p, encoding='utf-8'))
        target = 'material' if cat == 'ammo' else cat
        for o in d.get('offers', []):
            e = o.get('entry', {}) or {}
            item = None; count = None
            if e.get('name'):
                item = 'minecraft:' + e['name'] if ':' not in e['name'] else e['name']
            else:
                r = o.get('recipe') or {}
                if r.get('base'):
                    item = 'minecraft:' + r['base'] if ':' not in r['base'] else r['base']
                    count = [int(r.get('min',1)), int(r.get('max', r.get('min',1)))]
            if not item: stats['entry_without_item'] += 1; continue
            mods = []
            for m in e.get('modifier', []) or []:
                res = convert_modifier(m)
                if not res: continue
                kind, value = res
                if kind == 'count': count = value
                else: mods.append(value)
            entry = {'item': item, 'weight': int(o.get('weight', 1))}
            if count and (count[0] != 1 or count[1] != 1): entry['count'] = count
            if mods: entry['modifiers'] = mods
            merged[target].append(entry)
    for cat in CATS:
        if not merged[cat]: continue
        entries = merged[cat]
        scale(entries)
        pool = {'schemaVersion': 2, 'id': 'rims:pubb/%s/%s' % (tier, cat), 'tier': tier, 'category': cat,
                'defaults': {'weight': 1, 'count': [1,1]}, 'entries': entries}
        path = os.path.join(OUT, 'pubb', tier); os.makedirs(path, exist_ok=True)
        json.dump(pool, open(os.path.join(path, cat + '.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=2)
        rows.append([tier, cat, len(entries), sum(1 for e in entries if 'modifiers' in e), sum(1 for e in entries if 'count' in e)])

for tier in TIERS:
    rs = [r for r in rows if r[0] == tier]
    raw = {}
    for r in rs:
        raw[r[1]] = r[2]
    entries = [{'pool': 'rims:pubb/%s/%s' % (tier, r[1]), 'weight': 1} for r in rs]
    json.dump({'schemaVersion': 2, 'id': 'rims:pubb/%s' % tier, 'tier': tier, 'entries': entries},
              open(os.path.join(OUT, 'pubb', tier + '.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=2)
json.dump({'schemaVersion': 2, 'id': 'rims:pubb/draw', 'entries': [
    {'pool': 'rims:pubb/rare', 'weight': 90}, {'pool': 'rims:pubb/epic', 'weight': 9},
    {'pool': 'rims:pubb/legendary', 'weight': 1}]},
    open(os.path.join(OUT, 'pubb', 'draw.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=2)

report = {
    'schemaVersion': 1,
    'pools': len(rows),
    'entries': sum(r[2] for r in rows),
    'poolsWithModifiers': sum(1 for r in rows if r[3] > 0),
    'rows': [{'tier': r[0], 'category': r[1], 'entries': r[2], 'withModifiers': r[3], 'withCount': r[4]}
             for r in rows],
    'stats': dict(stats),
    'unmapped': dict(unmapped),
    'tag_misses': dict(tag_misses),
}
print('pools', report['pools'])
print('entries', report['entries'], 'with modifiers', sum(r[3] for r in rows))
print('stats', dict(stats))
print('unmapped', dict(unmapped))
print('tag misses', dict(tag_misses))
json.dump(report, open(os.path.join(OUT, 'conversion-report.json'),'w',encoding='utf-8'),
          ensure_ascii=False, indent=2)