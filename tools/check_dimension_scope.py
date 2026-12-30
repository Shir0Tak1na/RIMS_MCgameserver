#!/usr/bin/env python3
"""回归检查：Minecraft 26.3 无位置参数选择器的维度作用域。

背景：execute in <dim> 单独不会限制不带 distance/x/y/z/dx/dy/dz 的 @a/@e。
场内破坏性命令必须带位置条件，或只操作本数据包自己打上的专属 tag。
本脚本只做静态断言；实机语义证据见 docs/修复报告_跨维度选择器_2026-12-24.md。
用法：python tools/check_dimension_scope.py [仓库根目录]
"""
import re
import sys
from pathlib import Path

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent)
DATA = ROOT / "data"
POSITIONAL = ("distance=", "x=", "y=", "z=", "dx=", "dy=", "dz=")
DIMENSIONS = r"(?:pubb:arena|bridge:arena|colorparty:arena|swon:arena|pit:arena|minecraft:(?:overworld|the_nether|the_end))"
KILL_SELECTOR = re.compile(r"\bkill\s+@e\[([^\[\]]+)\]")
OWN_TAG = re.compile(r"(?:^|,)tag=(?!\!)[a-zA-Z_][a-zA-Z0-9_]*")
KNOWN_SELECTOR_CONTEXTS = ("@a[", "@e[")

errors = []
warnings = []


def lines(rel):
    p = DATA / rel
    return [(i, l.strip()) for i, l in enumerate(p.read_text(encoding="utf-8").splitlines(), 1) if l.strip() and not l.strip().startswith("#")]


def require(cond, msg):
    if not cond:
        errors.append(msg)


def scoped_args(args):
    return any(k in args for k in POSITIONAL) or bool(OWN_TAG.search(args))


# 1) PUBB ext/tick：每种实体每 tick 只能被驱动一次。这里的裸 @e 是故意的全维扫描（at @s 保持实体本维）。
rel = "pubb/function/ext/tick.mcfunction"
body = lines(rel)
for target in ("projectile/tick/fly", "trap/tick/unarmed", "trap/tick/armed", "trap/tick/scan_item"):
    hits = [(n, l) for n, l in body if l.startswith("execute in ") and target in l]
    require(len(hits) == 1, f"{rel}: {target} 应由且仅由一条心跳驱动，实际 {len(hits)} 条")
    require(all("distance=" not in l for _, l in hits), f"{rel}: {target} 的全局扫描不应误加 distance（会漏掉场地外扩展实体）")
require(any("rims_invisible" in l for _, l in body) and any("player_knock_tick" in l for _, l in body), f"{rel}: 尾部隐身/击退维护丢失")

# 2) SWON：场内实体清理/标签扫描不得越维。
for rel, needle in [
    ("swon/function/game/start.mcfunction", "kill @e[type=minecraft:item,distance=0..]"),
    ("swon/function/arena/done.mcfunction", "kill @e[type=minecraft:item,distance=0..]"),
    ("swon/function/disaster/effects/main/carnival/end.mcfunction", "kill @e[type=minecraft:area_effect_cloud,distance=0..]"),
]:
    require(any(needle in l for _, l in lines(rel)), f"{rel}: 缺少受维度限制的 {needle}")
rel = "swon/function/disaster/effects/main/lava/rise.mcfunction"
item_lines = [(n, l) for n, l in lines(rel) if "@e[type=minecraft:item" in l]
require(len(item_lines) == 3 and all("distance=0.." in l for _, l in item_lines), f"{rel}: 三条掉落物扫描都必须带 distance=0..")
rel = "swon/function/disaster/effects/add/hot_potato/end.mcfunction"
require(all("distance=0.." in l for _, l in lines(rel) if "@e[type=minecraft:item" in l), f"{rel}: 山芋星掉落物清理未限域")
for rel in [
    "disaster/event/reset_world/arena.mcfunction",
    "disaster/effects/add/air_pressure/end.mcfunction", "disaster/effects/add/alliance/end.mcfunction",
    "disaster/effects/add/blind/end.mcfunction", "disaster/effects/add/famine/end.mcfunction",
    "disaster/effects/add/frail/end.mcfunction", "disaster/effects/add/gravity/end.mcfunction",
    "disaster/effects/clause/stimulant/end.mcfunction", "disaster/effects/clause/tough/end.mcfunction",
]:
    rel = "swon/function/" + rel
    for n, l in lines(rel):
        if "@a[tag=swon_participant]" in l:
            errors.append(f"{rel}:{n}: 报名者在场外时也会被清理；应写 @a[tag=swon_participant,distance=0..]")

# 3) PUBB：事件入口/最近实体查找/全局死亡计数。
rel = "pubb/function/death/tick.mcfunction"
body = lines(rel)
require(len(body) == 4 and all("@a[tag=alive,distance=0..]" in l for _, l in body), f"{rel}: 四条死亡处理都只能面向 arena 内的存活参赛者")
rel = "pubb/function/death/drop.mcfunction"
hits = [(n, l) for n, l in lines(rel) if "@e[type=item,tag=corpse_drop" in l]
require(len(hits) == 28 and all("distance=0.." in l for _, l in hits), f"{rel}: 28 处 corpse_drop 最近物品查找都必须带 distance=0..")
for rel, needle in [("pubb/function/killfeed/attack.mcfunction", "@a[tag=kf_hurt,limit=1,sort=nearest,distance=0..]"), ("pubb/function/itemkiller.mcfunction", "kill @e[type=item,distance=0..]")]:
    require(sum(needle in l for _, l in lines(rel)) == (2 if "attack" in rel else 1), f"{rel}: 缺少限域写法 {needle}")
for rel in ("pubb/function/killfeed/hurt.mcfunction", "pubb/function/killfeed/attack.mcfunction"):
    body = lines(rel)
    require(len(body) >= 2 and body[0][1].startswith("advancement revoke @s") and body[1][1] == "execute unless dimension pubb:arena run return 0", f"{rel}: 只有 revoke 可无条件执行，其余须先限定 pubb:arena")

# 3b) SWON：近战归因必须先限定 swon:arena 且受害者查找与后续分发均带 distance=0..。
rel = "swon/function/trace_adapt/attack.mcfunction"
body = lines(rel)
require(len(body) >= 2 and body[0][1].startswith("advancement revoke @s") and body[1][1] == "execute unless dimension swon:arena run return 0", f"{rel}: 只有 revoke 可无条件执行，其余须先限定 swon:arena")
require(sum("@a[tag=swon_alive,tag=swon_hit_recv,limit=1,sort=nearest,distance=0..]" in l for _, l in body) == 2, f"{rel}: 受害者归因缺少 distance=0.. 维度限制")
require(any("@a[tag=swon_alive,distance=0..]" in l for _, l in body), f"{rel}: 后续 swon:disaster/player_attack/victim 分发缺少 distance=0.. 维度限制")

# 4) Bridge：只处理已在场内的未编队玩家；原因适配只在 arena 写账。
rel = "bridge/function/tick.mcfunction"
spec = [(n, l) for n, l in lines(rel) if "run tag @s add br_spec" in l]
require(len(spec) == 4 and all("distance=0.." in l for _, l in spec), f"{rel}: br_spec 发放必须只选 bridge:arena 内的玩家")
rel = "bridge/function/game/late_join.mcfunction"
join = [(n, l) for n, l in lines(rel) if "run function bridge:game/join_now" in l]
require(len(join) == 4 and all("distance=0.." in l for _, l in join), f"{rel}: late_join 不得从场外征召")
for name in ("cause_fall", "cause_melee", "cause_projectile"):
    rel = f"bridge/function/trace_adapt/{name}.mcfunction"
    body = lines(rel)
    require(len(body) == 4 and body[0][1].startswith("advancement revoke @s") and all(l.startswith("execute if dimension bridge:arena run ") for _, l in body[1:]), f"{rel}: 只有 revoke 可无条件执行，其余须限定 bridge:arena")
rel = "bridge/function/trace_adapt/attack.mcfunction"
require(any("@a[scores={trace_win=1..},limit=1,sort=nearest,distance=0..]" in l for _, l in lines(rel)), f"{rel}: 最近受伤者候选未限域")

# 5) Probe / Colorparty 低危串维。
rel = "probe/function/pubb.mcfunction"
body = [l for _, l in lines(rel)]
hits = [(n, l) for n, l in lines(rel) if "#z_run zone_state" in l]
require(len(hits) == 2 and not any("zonez_centre" in l for l in body), f"{rel}: 毒圈探针必须查新的权威 zone_state，而不是旧圈心标记")
rel = "probe/function/anomaly.mcfunction"
body = [l for _, l in lines(rel)]
hits = [(n, l) for n, l in lines(rel) if "#z_init zone_state" in l]
require(len(hits) == 2 and not any("zonez_centre" in l for l in body), f"{rel}: 毒圈异常检查必须查新的权威 zone_state，而不是旧圈心标记")
for rel in ["colorparty/function/round/tick.mcfunction", "colorparty/function/round/collapse.mcfunction", "colorparty/function/player/eliminate.mcfunction", "colorparty/function/game/win.mcfunction"]:
    for n, l in lines(rel):
        if "playsound " in l and " 0 201 0 " in l or ("playsound " in l and "~ ~ ~" in l):
            require("master @a[distance=0..]" in l, f"{rel}:{n}: 固定场地音效不应把其他维度玩家当听众")

# 6) Pit：天坑的场地清理只能在 pit:arena；击杀奖励进度必须每次回收并校验仍在场内。
#    begin 只在 build 之前清一次非玩家实体（允许地图 build 自建实体，由 cleanup 或下一局建场清掉）。
for rel, expected in [
    ("pit/function/session/begin.mcfunction", 1),
    ("pit/function/session/stop.mcfunction", 1),
    ("pit/function/session/tick.mcfunction", 2),
]:
    hits = [(n, l) for n, l in lines(rel) if "kill @e[" in l]
    require(len(hits) == expected, f"{rel}: 预期 {expected} 条实体清理，实际 {len(hits)} 条")
    for n, l in hits:
        require("distance=0.." in l, f"{rel}:{n}: 天坑实体清理缺少 distance=0..，会波及其他维度")
rel = "pit/function/reward/kill.mcfunction"
body = lines(rel)
require(bool(body) and body[0][1] == "advancement revoke @s only pit:on_kill", f"{rel}: 击杀奖励必须先重新解锁 pit:on_kill，否则只有首次击杀生效")
require(any("execute in pit:arena positioned 0 -60 0 unless entity @s[type=minecraft:player,tag=pit_player,distance=0..100000000] run return 0" in l for _, l in body), f"{rel}: 击杀奖励必须确认击杀者在 pit:arena 内")

# 7) 通用静态护栏：execute in 场内的 kill @e 不得裸选普通实体。
#    专属 tag（本包生成物）允许全局兜底清残留。
for p in sorted(DATA.rglob("*.mcfunction")):
    rel = p.relative_to(DATA).as_posix()
    for n, l in enumerate(p.read_text(encoding="utf-8").splitlines(), 1):
        s = l.strip()
        if not s or s.startswith("#"):
            continue
        if re.search(r"\bexecute\b.*\bin\s+" + DIMENSIONS + r"\b", s):
            for m in KILL_SELECTOR.finditer(s):
                args = m.group(1)
                if not scoped_args(args):
                    errors.append(f"data/{rel}:{n}: execute in 内的 kill @e 缺少位置限制，也不是专属 tag：@e[{args}]")
            # 仅告警：全服自动报名/清理的既有设计，修复需显式报名名单，不在本静态护栏自动判死刑。
            if re.search(r"\b(?:clear|gamemode\s+\w+)\b", s) and re.search(r"@a(?:\[[^\]]*\])?\s*$", s):
                if not any(k in s for k in POSITIONAL):
                    warnings.append(f"data/{rel}:{n}: execute in 内的 clear/gamemode 仍使用无位置参数 @a（确认是否按全局名单有意为之）")

if errors:
    print(f"维度作用域检查失败：{len(errors)} 条")
    for e in errors:
        print("  ERROR " + e)
else:
    print("维度作用域回归检查 OK：PUBB ext/tick 单次驱动、SWON/PUBB/Pit 实体清理、Bridge 招募、圈心探针与场地音效均符合预期。")
if warnings:
    print(f"\n告警 {len(warnings)} 条（不阻止通过；多为待办的显式报名/全服清理架构）：")
    for w in warnings:
        print("  WARN " + w)
sys.exit(1 if errors else 0)
