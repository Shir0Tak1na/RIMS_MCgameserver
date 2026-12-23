# @s = 攻击者：把 attack_damage 拆成来源，再算上力量
# 白值（add_value）：基 / 剑 / 锭 —— 直接相加；乘算（add_multiplied_total）：燧 —— 把总和再乘 (1+x)
# 全部直接读游戏里的实时数值（attribute ... modifier value get），不靠背包数量反推
scoreboard players set #atk trace_vals 0
execute store result score #atk trace_vals run attribute @s minecraft:attack_damage get 1000
# 空手基础 1.0
scoreboard players operation #bas trace_vals = #c1000 trace_vals
# 手上武器自带的那份（原版物品用这个修饰符 id）
scoreboard players set #wep trace_vals 0
execute store result score #wep trace_vals run attribute @s minecraft:attack_damage modifier value get minecraft:base_attack_damage 1000
# 锭剑（pubb:ingot_sword，白值）
scoreboard players set #ing trace_vals 0
execute store result score #ing trace_vals run attribute @s minecraft:attack_damage modifier value get pubb:ingot_sword 1000
# 异色燧石（rims:tint_flint，乘算）：读到的是「+X‰」，不是白值
scoreboard players set #fli trace_vals 0
execute store result score #fli trace_vals run attribute @s minecraft:attack_damage modifier value get rims:tint_flint 1000
# 展示用：燧石按百分比显示（#fli 的 ‰ 正好等于「百分比 ×10」）
scoreboard players operation #flp trace_vals = #fli trace_vals
# 力量：不在属性里，伤害结算时另加，每级 +3
scoreboard players set #strlv trace_vals -1
execute if data entity @s active_effects[{id:"minecraft:strength"}] store result score #strlv trace_vals run data get entity @s active_effects[{id:"minecraft:strength"}].amplifier
scoreboard players add #strlv trace_vals 1
execute if score #strlv trace_vals matches ..0 run scoreboard players set #strlv trace_vals 0
scoreboard players operation #str trace_vals = #strlv trace_vals
scoreboard players operation #str trace_vals *= #c3000 trace_vals
# 余 = 属性总量 − (基+剑+锭) × (1+燧‰/1000)：新修饰符 / 附魔 / 暴击都会落这里，总数不会因此算错
scoreboard players operation #tmp trace_vals = #bas trace_vals
scoreboard players operation #tmp trace_vals += #wep trace_vals
scoreboard players operation #tmp trace_vals += #ing trace_vals
scoreboard players operation #tmp2 trace_vals = #fli trace_vals
scoreboard players operation #tmp2 trace_vals += #c1000 trace_vals
scoreboard players operation #tmp trace_vals *= #tmp2 trace_vals
scoreboard players operation #tmp trace_vals /= #c1000 trace_vals
scoreboard players operation #oth trace_vals = #atk trace_vals
scoreboard players operation #oth trace_vals -= #tmp trace_vals
execute if score #oth trace_vals matches ..-1 run scoreboard players set #oth trace_vals 0
# 有效攻击力 = 属性 + 力量
scoreboard players operation #eff trace_vals = #atk trace_vals
scoreboard players operation #eff trace_vals += #str trace_vals
function trace:weapon
# 玩法钩子：自制武器名（无参钩子，走 call_hook）；此刻 @s 仍是攻击者
data remove storage trace:data arg.f
data modify storage trace:data arg.f set from storage trace:data cfg.hook_weapon
# 上面先 remove：cfg 里没有钩子时 set from 会失败并留下上一次的旧值（会跑 PUBB 的公示/飘字）
execute if data storage trace:data arg.f run function trace:call_hook with storage trace:data arg
# 附魔：先把手持槽位写进 ctx，再由宏读 Inventory —— 主手物品的附魔名会追加到攻击侧明细串里
execute store result score #slot trace_vals run data get entity @s SelectedItemSlot
execute store result storage trace:data ctx.slot int 1 run scoreboard players get #slot trace_vals
function trace:enchant with storage trace:data ctx
