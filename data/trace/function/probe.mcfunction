# 只读自检：把攻/防拆解的原始值打出来，并检查「修饰符读不到」这类静默失败
tellraw @s {"text":"════ 伤害追溯自检 ════","color":"#95ffe9","bold":true}
# 快照保存玩法钩子与共享上下文，自检期间断开钩子并在结束后恢复，保证不触发玩法副作用。
data modify storage trace:data probe_ctx set from storage trace:data ctx
data modify storage trace:data probe_cfg set from storage trace:data cfg
data remove storage trace:data cfg.hook_weapon
function trace:zero
function trace:side_atk
function trace:side_def
data modify storage trace:data ctx set from storage trace:data probe_ctx
data modify storage trace:data cfg set from storage trace:data probe_cfg
data remove storage trace:data probe_ctx
data remove storage trace:data probe_cfg
tellraw @s [{"text":"攻击 属性 ","color":"gray"},{"score":{"name":"#atk","objective":"trace_vals"}},{"text":"‰ = 基 ","color":"gray"},{"score":{"name":"#bas","objective":"trace_vals"}},{"text":" + 剑 ","color":"gray"},{"score":{"name":"#wep","objective":"trace_vals"}},{"text":" + 锭 ","color":"gray"},{"score":{"name":"#ing","objective":"trace_vals"}},{"text":" + 燧 ","color":"gray"},{"score":{"name":"#fli","objective":"trace_vals"}},{"text":" + 余 ","color":"gray"},{"score":{"name":"#oth","objective":"trace_vals"}},{"text":"（力量 ","color":"gray"},{"score":{"name":"#str","objective":"trace_vals"}},{"text":"）","color":"gray"}]
tellraw @s [{"text":"防御 甲 ","color":"gray"},{"score":{"name":"#arm","objective":"trace_vals"}},{"text":"‰ · 韧 ","color":"gray"},{"score":{"name":"#tou","objective":"trace_vals"}},{"text":"‰ · 减伤率 ","color":"gray"},{"score":{"name":"#red","objective":"trace_vals"}},{"text":" ‰(百分比×10) · 抗性级 ","color":"gray"},{"score":{"name":"#reslv","objective":"trace_vals"}},{"text":" · 吸收 ","color":"gray"},{"score":{"name":"#abs","objective":"trace_vals"}},{"text":"‰","color":"gray"}]
# 武器修饰符：手上有剑却读到 0，说明 minecraft:base_attack_damage 这个 id 在本版本里不对
execute if score #wep trace_vals matches 1.. run tellraw @s {"text":"✓ 武器修饰符（minecraft:base_attack_damage）读取正常","color":"green"}
execute if items entity @s weapon.mainhand minecraft:iron_sword if score #wep trace_vals matches 0 run tellraw @s {"text":"✗ 手持铁剑却读不到武器修饰符 —— 攻击力会整段落进「余」","color":"red"}
execute if items entity @s weapon.mainhand minecraft:netherite_sword if score #wep trace_vals matches 0 run tellraw @s {"text":"✗ 手持下界合金剑却读不到武器修饰符","color":"red"}
execute if score #ing trace_vals matches 1.. run tellraw @s {"text":"✓ 锭剑修饰符（pubb:ingot_sword）读取正常","color":"green"}
execute if score #fli trace_vals matches 1.. run tellraw @s {"text":"✓ 异色燧石修饰符（rims:tint_flint）读取正常","color":"green"}
# 本局计数与运行状态
tellraw @s [{"text":"本局 输出 ","color":"gray"},{"score":{"name":"@s","objective":"trace_out"}},{"text":"（×100）· 承伤 ","color":"gray"},{"score":{"name":"@s","objective":"trace_in"}},{"text":" · 命中 ","color":"gray"},{"score":{"name":"@s","objective":"trace_hits"}},{"text":" 次 · 待结算 ","color":"gray"},{"score":{"name":"@s","objective":"trace_pend"}}]
tellraw @s [{"text":"追踪 tag=","color":"gray"},{"selector":"@s[tag=trace_on]"},{"text":" · id ","color":"gray"},{"score":{"name":"@s","objective":"trace_id"}},{"text":" · 钩子 ","color":"gray"},{"nbt":"cfg","storage":"trace:data"}]
execute if data storage trace:data last run tellraw @s {"text":"✓ 最近一次伤害的快照在位（/trigger trace_panel set 2）","color":"green"}
execute unless data storage trace:data last run tellraw @s {"text":"· 还没有记录到任何伤害","color":"dark_gray"}
# 附魔自检：上面 side_atk 已经读过主手附魔，这里把三个探测分数打出来（1=读到，0=没读到）
tellraw @s [{"text":"附魔 锋利 ","color":"gray"},{"score":{"name":"#en1","objective":"trace_vals"}},{"text":" · 亡灵杀手 ","color":"gray"},{"score":{"name":"#en2","objective":"trace_vals"}},{"text":" · 节肢杀手 ","color":"gray"},{"score":{"name":"#en3","objective":"trace_vals"}},{"text":" · 手持槽 ","color":"gray"},{"score":{"name":"#slot","objective":"trace_vals"}}]
# 上下文自检：这三项是「受害者自己的」，不该是全局共享的
tellraw @s [{"text":"上下文 原因码 ","color":"gray"},{"score":{"name":"@s","objective":"trace_cause"}},{"text":" · 类别码 ","color":"gray"},{"score":{"name":"@s","objective":"trace_kind"}},{"text":" · 穿透 ","color":"gray"},{"score":{"name":"@s","objective":"trace_byp"}}]
# 构建标记：用来区分「审计修复前 / 后」的包（版本号同为 0.8.0，只能靠这个认）
tellraw @s {"text":"构建 0.9.1+20261228-233318","color":"#ffd36e","bold":true}
