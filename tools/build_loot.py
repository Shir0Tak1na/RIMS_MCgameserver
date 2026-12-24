#!/usr/bin/env python3
"""Build PUBB loot tables from loot_source/pubb. Run: python tools/build_loot.py [--check]."""
from pathlib import Path
import argparse, copy, json, shutil, sys

REPO=Path(__file__).resolve().parents[1]
SRC=REPO/"loot_source/pubb"
DATA=REPO/"data"
LT=DATA/"pubb/loot_table"
ALIASES=[LT/n for n in ("poor.json","medium.json","rich.json","care_package.json")]+[DATA/"opencase/loot_table"/n for n in ("poor.json","medium.json","rich.json")]
OWNED_DIRS=[LT/"tier",LT/"offer",LT/"draw",LT/"roll",LT/"tint",LT/"gift"]
LEGACY_PATHS=[LT/n for n in ("legacy.json","bonus.json","bonus","poor","medium","rich","materials","cocktails.json","cocktails","artifact_reduced.json","tactical.json","not_today.json")]+[DATA/"opencase/loot_table"]

def load(p): return json.loads(p.read_text(encoding="utf-8"))
def dump(o): return json.dumps(o,ensure_ascii=False,indent=2)+"\n"
def short(s): return s.split(":",1)[-1] if isinstance(s,str) else s
def mods(e):
    m=e.get("modifier",e.get("functions",[])); return m if isinstance(m,list) else [m]
def mtype(m): return short(m.get("type",m.get("function")))
def setmods(e,ms):
    e.pop("functions",None)
    if ms: e["modifier"]=ms
    else: e.pop("modifier",None)
def stamp(entry,rarity,category,rare,cats):
    e=copy.deepcopy(entry); e.pop("weight",None); e.pop("quality",None)
    ms=mods(e); sc=next((m for m in ms if mtype(m)=="set_components"),None)
    if sc is None:
        sc={"type":"minecraft:set_components","components":{}}; ms.append(sc)
    cs=sc.setdefault("components",{})
    k=next((k for k in cs if short(k)=="lore"),"minecraft:lore")
    old=cs.get(k,[])
    if isinstance(old,dict): old=[old]
    if isinstance(old,str): old=[{"text":old,"italic":False}]
    old=copy.deepcopy(old) if isinstance(old,list) else []
    c=cats[category]
    if rarity is not None:
        r=rare[rarity]
        old.append({"text":f"{r['english']} | {r['chinese']}","color":r["color"],"bold":True,"italic":False})
    # Category is a separate line with its own color; only the rarity line is bold.
    old.append({"text":f"{c['english']} | {c['chinese']}","color":c.get("color","#AAAAAA"),"bold":False,"italic":False})
    cs[k]=old; setmods(e,ms); return e

def read_stock(id):
    rel=id.split(":",1)[1]+".json"; raw=load(LT/rel)
    pools=raw.get("pools",[]); assert len(pools)==1,id
    es=pools[0].get("entries",[]); assert len(es)==1,(id,"expected one stock entry")
    e=copy.deepcopy(es[0]); assert e.get("type")=="minecraft:item",id
    e.pop("weight",None); e.pop("quality",None)
    ks=[m for m in mods(e) if mtype(m)!="set_count"]; setmods(e,ks)
    return e

def rawwith(entries,rolls): return {"type":"minecraft:generic","pools":[{"rolls":rolls,"entries":entries}]}
def asref(id,weight=None,quality=None):
    e={"type":"minecraft:loot_table","value":id}
    if weight is not None:e["weight"]=weight
    if quality is not None:e["quality"]=quality
    return e

def build_gifts(rare,cats,tint):
    """Build the distinct-variant bundle for carepackage (extra tinted gifts)."""
    from fractions import Fraction
    from itertools import combinations
    import math
    cfg=load(SRC/"gift.json")["carepackage"]
    fams=cfg["families"]; fids=[f["id"] for f in fams]; assert len(fids)==len(set(fids))
    fmap={f["id"]:f for f in fams}; assert all(f["weight"]>0 for f in fams)
    count=cfg["pieces_per_kind"]; assert count["type"]=="minecraft:uniform" and 1<=count["min"]<=count["max"]
    out={}; ids_by_family={}
    for fam in fams:
        fid=fam["id"]; group=tint[fam["group"]]; kind=fam["kind"]
        ids=[v["variants"][kind] for v in group.values() if kind in v["variants"]]
        assert ids and len(ids)==len(set(ids)), (fid,"variants must be nonempty and distinct")
        ids_by_family[fid]=ids; entries=[]
        for sid in ids:
            e=stamp(read_stock(sid),None,fam["category"],rare,cats)
            e["weight"]=1
            setmods(e,mods(e)+[{"type":"minecraft:set_count","count":copy.deepcopy(count)}])
            entries.append(e)
        out[f"pubb/loot_table/gift/carepackage/{fid}.json"]=rawwith(entries,1)
    # Families are disjoint. Choose distinct families without replacement, one variant in each.
    # kind_count_weights and family weights are normalized inside their group, so entry
    # weights are integer-scaled rational probabilities rather than raw sums.
    kw={int(k):v for k,v in cfg["kind_count_weights"].items()}; assert kw and all(v>0 for v in kw.values())
    choices=[]
    for k,w in sorted(kw.items()):
        cs=list(combinations(fids,k)); assert cs
        prods=[math.prod(fmap[f]["weight"] for f in c) for c in cs]; total=sum(prods)
        choices += [(c,Fraction(w,1)*prods[i]/total) for i,c in enumerate(cs) if prods[i]]
    assert choices
    scale=1
    for _,prob in choices: scale=math.lcm(scale,prob.denominator)
    iw=[int(prob*scale) for _,prob in choices]; assert all(w>0 for w in iw)
    g=math.gcd(*iw); refs=[]
    for (comb,_),weight in zip(choices,iw):
        cid="__".join(comb); pools=[{"rolls":1,"entries":[asref("pubb:gift/carepackage/"+f,1)]} for f in comb]
        out[f"pubb/loot_table/gift/carepackage/{cid}.json"]={"type":"minecraft:generic","pools":pools}
        refs.append(asref("pubb:gift/carepackage/"+cid,weight//g))
    out["pubb/loot_table/gift/carepackage.json"]=rawwith(refs,1)
    return out

def build_expected():
    rare=load(SRC/"rarity.json"); cats=load(SRC/"categories.json"); tint=load(SRC/"tint.json"); recipes=load(SRC/"recipes.json")["recipes"]
    gifts=build_gifts(rare,cats,tint)
    out={}
    # Static recipes keep an original template + explicit variants. The pool rolls count makes each piece independent.
    for rr in recipes:
        t=rr["tier"]; fam=rr["family"]; base=rr["base"]; cat="material" if fam=="material" else "food"
        original=stamp(rr["original"],t,cat,rare,cats); entries=[]
        if fam=="material": original["weight"]=9; entries.append(original)
        elif fam=="food": original["weight"]=27; entries.append(original)
        else: raise AssertionError(fam)
        family=tint["materials" if fam=="material" else "foods"].get(base)
        assert family is not None,(fam,base)
        variants=list(family["variants"].values()) if isinstance(family["variants"],dict) else family["variants"]
        for sid in variants:
            v=stamp(read_stock(sid),t,cat,rare,cats); v["weight"]=1; entries.append(v)
        rolls={"type":"minecraft:uniform","min":rr["min"],"max":rr["max"]}
        out[f"pubb/loot_table/tint/{rr['id']}.json"]=rawwith(entries,rolls)
    for path in sorted((SRC/"tiers").glob("*.json")):
        t=load(path); tid=t["id"]; refs=[]
        for c in t["categories"]:
            cat=c["category"]; entries=[]
            for i,o in enumerate(load(SRC/"offers"/tid/(cat+".json"))["offers"]):
                if "recipe" in o:
                    rr=o["recipe"]; id=rr["id"]; ref=asref("pubb:tint/"+id,o["weight"]); refs_recipe=id
                else:
                    e=copy.deepcopy(o["entry"]); e["weight"]=o["weight"]; entries.append(e); continue
                entries.append(ref)
            out[f"pubb/loot_table/offer/{tid}/{cat}.json"]=rawwith(entries,1)
            refs.append(asref("pubb:offer/"+tid+"/"+cat,c["weight"]))
        if t.get("empty_weight",0)>0:
            refs.append({"type":"minecraft:empty","weight":t["empty_weight"]})
        tier_table=rawwith(refs,t["rolls"])
        if tid=="carepackage": tier_table["pools"].append({"rolls":1,"entries":[asref("pubb:gift/carepackage",1)]})
        out[f"pubb/loot_table/tier/{tid}.json"]=tier_table
    # Raw tier/* is promotion-free (SWON and raw consumers use it directly).
    # draw/rare and draw/epic are complete rewards like raw tiers; every category entry in each roll
    # routes to roll/<start>/<category>, which independently picks that same category from a higher tier.
    order=["rare","epic","legendary"]; ucfg=load(SRC/"upgrade.json"); den=ucfg["promote_denominator"]
    assert ucfg["promote_numerator"]==1 and isinstance(den,int) and den>0
    from fractions import Fraction
    import math
    for i,start in enumerate(order[:-1]):
        start_tier=load(SRC/"tiers"/(start+".json")); entries=[]
        for c in start_tier["categories"]:
            cat=c["category"]; entries.append(asref(f"pubb:roll/{start}/{cat}",c["weight"]))
            # One chosen category roll: stop at this tier with (den-1)/den, or promote with 1/den.
            # rare may promote epic→legendary again in the same roll; epic has only one promotion.
            weights={}; cur=Fraction(1)
            for k in order[i:]:
                if k!="legendary":
                    weights[k]=cur*Fraction(den-1,den)
                    cur*=Fraction(1,den)
                else:
                    weights[k]=cur
            scale=den**(len(order)-1-i)
            iw={k:int(v*scale) for k,v in weights.items()}; assert all(v*scale==iw[k] for k,v in weights.items())
            g=math.gcd(*iw.values()); iw={k:v//g for k,v in iw.items()}
            roll_entries=[asref(f"pubb:offer/{k}/{cat}",iw[k]) for k in order[i:] if iw.get(k,0)>0]
            out[f"pubb/loot_table/roll/{start}/{cat}.json"]=rawwith(roll_entries,1)
        if start_tier.get("empty_weight",0): entries.append({"type":"minecraft:empty","weight":start_tier["empty_weight"]})
        out[f"pubb/loot_table/draw/{start}.json"]=rawwith(entries,start_tier["rolls"])
    out["pubb/loot_table/draw/legendary.json"]=rawwith([asref("pubb:tier/legendary",1)],1)
    out["pubb/loot_table/draw/carepackage.json"]=rawwith([asref("pubb:tier/carepackage",1)],1)
    for tier in ("rare","epic","legendary"):out[f"pubb/loot_table/draw/{tier}.json"]
    alias_to={**{n:"draw/"+t for n,t in zip(("poor","medium","rich"),("rare","epic","legendary"))},"care_package":"draw/carepackage"}
    for old,target in alias_to.items():out[f"pubb/loot_table/{old}.json"]=rawwith([asref("pubb:"+target,1)],1)
    for old,target in zip(("poor","medium","rich"),("rare","epic","legendary")):out[f"opencase/loot_table/{old}.json"]=rawwith([asref("pubb:draw/"+target,1)],1)
    out.update(gifts)
    return {k:dump(v) for k,v in out.items()}

def owned_actual():
    got={}
    for d in OWNED_DIRS:
        if d.exists():
            for p in d.rglob("*"):
                if p.is_file():got[p.relative_to(DATA).as_posix()]=p.read_text(encoding="utf-8")
    for p in ALIASES:
        if p.exists():got[p.relative_to(DATA).as_posix()]=p.read_text(encoding="utf-8")
    return got

def main():
    ap=argparse.ArgumentParser(); ap.add_argument("--check",action="store_true"); args=ap.parse_args()
    exp=build_expected(); act=owned_actual()
    if args.check:
        diff=sorted([k for k in exp if k not in act]+[k for k in act if k not in exp]+[k for k in exp if k in act and exp[k]!=act[k]])
        legacy=[p.relative_to(DATA).as_posix() for p in LEGACY_PATHS if p.exists() and p not in ALIASES and p != DATA/"opencase/loot_table"]
        if diff or legacy:
            print("OUT OF DATE",len(diff),"stale legacy",legacy[:50]);print("\n".join(diff[:50]));sys.exit(1)
        print(f"loot source OK: {len(exp)} generated tables match source");return
    for d in OWNED_DIRS:
        if d.exists():shutil.rmtree(d)
    for p in LEGACY_PATHS:
        if p.is_file() or p.is_symlink():p.unlink()
        elif p.is_dir():shutil.rmtree(p)
    for rel,text in exp.items():
        p=DATA/rel; p.parent.mkdir(parents=True,exist_ok=True); p.write_text(text,encoding="utf-8",newline="\n")
    print(f"generated {len(exp)} loot tables from loot_source/pubb")

if __name__=="__main__": main()
