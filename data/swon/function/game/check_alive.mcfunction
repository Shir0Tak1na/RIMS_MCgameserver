# 每 tick 数一次：场地里还活着的参赛者 / 场地里的参赛者（含已淘汰旁观）
scoreboard players set #alive swon_tmp 0
execute as @a[tag=swon_alive] at @s if dimension swon:arena run scoreboard players add #alive swon_tmp 1
scoreboard players set #participants swon_tmp 0
execute as @a[tag=swon_participant] at @s if dimension swon:arena run scoreboard players add #participants swon_tmp 1
# 只统计场地内的返场候选者，场外旁观不能阻止结算
scoreboard players set #necro_pending swon_tmp 0
execute as @a[tag=swon_necro_pending,tag=swon_participant] at @s if dimension swon:arena run scoreboard players add #necro_pending swon_tmp 1
# 掉线宽限：名册 = 在线存活 + 已淘汰 + 返场候选（累计数）。差集 > 0 说明有存活者/候选者离线。
scoreboard players set #missing swon_tmp 0
scoreboard players operation #missing swon_tmp = #roster swon_tmp
scoreboard players operation #missing swon_tmp -= #alive swon_tmp
scoreboard players operation #missing swon_tmp -= #elim swon_tmp
scoreboard players operation #missing swon_tmp -= #pending swon_tmp
execute if score #missing swon_tmp matches 1.. run scoreboard players add #dc_clock swon_tmp 1
execute if score #missing swon_tmp matches ..0 run scoreboard players set #dc_clock swon_tmp 0
execute if score #missing swon_tmp matches 1.. if score #dc_clock swon_tmp matches 200.. run function swon:game/forfeit_missing
# 没有存活者时已不存在可替代的击杀目标，即使有返场候选者也立即结算
# 猎杀者被淘汰 → 立即结束本局（不转移；优先于普通「最后存活」判胜）
execute if score #missing swon_tmp matches ..0 if data storage swon:runtime active[{id:"add/hunter"}] unless score #solo swon_tmp matches 1 unless entity @a[tag=swon_hunter,tag=swon_alive] run function swon:game/hunter_end
execute if score #state swon_state matches 5 run return 0
execute if score #missing swon_tmp matches ..0 if score #alive swon_tmp matches ..0 run function swon:game/end_zero
# 普通阶段允许返场候选者挑战唯一幸存者；进入终局后必须收敛，避免永久等待
execute if score #missing swon_tmp matches ..0 if score #alive swon_tmp matches 1..1 unless score #solo swon_tmp matches 1 if score #necro_pending swon_tmp matches 0 run function swon:game/win
execute if score #missing swon_tmp matches ..0 if score #alive swon_tmp matches 1..1 unless score #solo swon_tmp matches 1 if score #state swon_state matches 3..4 run function swon:game/win
