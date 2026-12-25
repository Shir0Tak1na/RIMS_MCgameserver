# 战斗进行中每 tick：断线判定 → 回血/高度追踪 → 击杀判定 → 虚空落水判定 → 超时判定
scoreboard players add #elapsed duel_tmp 1

# 1) 断线判定（#end_reason = 3）
scoreboard players set #p1_on duel_tmp 0
scoreboard players set #p2_on duel_tmp 0
execute if entity @a[tag=duel_p1] run scoreboard players set #p1_on duel_tmp 1
execute if entity @a[tag=duel_p2] run scoreboard players set #p2_on duel_tmp 1
execute if score #p1_on duel_tmp matches 0 if score #p2_on duel_tmp matches 0 run scoreboard players set #win_slot duel_tmp 0
execute if score #p1_on duel_tmp matches 0 if score #p2_on duel_tmp matches 0 run scoreboard players set #end_reason duel_tmp 3
execute if score #p1_on duel_tmp matches 0 if score #p2_on duel_tmp matches 0 run function duel:game/finish
execute if score #p1_on duel_tmp matches 0 if score #p2_on duel_tmp matches 0 run return 0
execute if score #p1_on duel_tmp matches 0 if score #p2_on duel_tmp matches 1 run scoreboard players set #win_slot duel_tmp 2
execute if score #p1_on duel_tmp matches 0 if score #p2_on duel_tmp matches 1 run scoreboard players set #end_reason duel_tmp 3
execute if score #p1_on duel_tmp matches 0 if score #p2_on duel_tmp matches 1 run function duel:game/finish
execute if score #p1_on duel_tmp matches 0 if score #p2_on duel_tmp matches 1 run return 0
execute if score #p1_on duel_tmp matches 1 if score #p2_on duel_tmp matches 0 run scoreboard players set #win_slot duel_tmp 1
execute if score #p1_on duel_tmp matches 1 if score #p2_on duel_tmp matches 0 run scoreboard players set #end_reason duel_tmp 3
execute if score #p1_on duel_tmp matches 1 if score #p2_on duel_tmp matches 0 run function duel:game/finish
execute if score #p1_on duel_tmp matches 1 if score #p2_on duel_tmp matches 0 run return 0

# 2) 追踪回复血量与当前 Y 坐标
execute as @a[tag=duel_fighter] run function duel:game/track_fighter

# 3) 死亡/击杀判定（#end_reason = 1）
scoreboard players set #p1_dead duel_tmp 0
scoreboard players set #p2_dead duel_tmp 0
execute if entity @a[tag=duel_p1,scores={duel_death=1..}] run scoreboard players set #p1_dead duel_tmp 1
execute if entity @a[tag=duel_p2,scores={duel_death=1..}] run scoreboard players set #p2_dead duel_tmp 1
execute if score #p1_dead duel_tmp matches 1 if score #p2_dead duel_tmp matches 1 run scoreboard players set #win_slot duel_tmp 0
execute if score #p1_dead duel_tmp matches 1 if score #p2_dead duel_tmp matches 1 run scoreboard players set #end_reason duel_tmp 1
execute if score #p1_dead duel_tmp matches 1 if score #p2_dead duel_tmp matches 1 run function duel:game/finish
execute if score #p1_dead duel_tmp matches 1 if score #p2_dead duel_tmp matches 1 run return 0
execute if score #p1_dead duel_tmp matches 1 run scoreboard players set #win_slot duel_tmp 2
execute if score #p1_dead duel_tmp matches 1 run scoreboard players set #end_reason duel_tmp 1
execute if score #p1_dead duel_tmp matches 1 run function duel:game/finish
execute if score #p1_dead duel_tmp matches 1 run return 0
execute if score #p2_dead duel_tmp matches 1 run scoreboard players set #win_slot duel_tmp 1
execute if score #p2_dead duel_tmp matches 1 run scoreboard players set #end_reason duel_tmp 1
execute if score #p2_dead duel_tmp matches 1 run function duel:game/finish
execute if score #p2_dead duel_tmp matches 1 run return 0

# 4) 虚空落水判定（#end_reason = 2，适用于 Sumo 等虚空图）
scoreboard players set #p1_fall duel_tmp 0
scoreboard players set #p2_fall duel_tmp 0
execute as @a[tag=duel_p1] if score @s duel_py <= #fall_y duel_tmp run scoreboard players set #p1_fall duel_tmp 1
execute as @a[tag=duel_p2] if score @s duel_py <= #fall_y duel_tmp run scoreboard players set #p2_fall duel_tmp 1
execute if score #p1_fall duel_tmp matches 1 if score #p2_fall duel_tmp matches 1 run scoreboard players set #win_slot duel_tmp 0
execute if score #p1_fall duel_tmp matches 1 if score #p2_fall duel_tmp matches 1 run scoreboard players set #end_reason duel_tmp 2
execute if score #p1_fall duel_tmp matches 1 if score #p2_fall duel_tmp matches 1 run function duel:game/finish
execute if score #p1_fall duel_tmp matches 1 if score #p2_fall duel_tmp matches 1 run return 0
execute if score #p1_fall duel_tmp matches 1 run scoreboard players set #win_slot duel_tmp 2
execute if score #p1_fall duel_tmp matches 1 run scoreboard players set #end_reason duel_tmp 2
execute if score #p1_fall duel_tmp matches 1 run function duel:game/finish
execute if score #p1_fall duel_tmp matches 1 run return 0
execute if score #p2_fall duel_tmp matches 1 run scoreboard players set #win_slot duel_tmp 1
execute if score #p2_fall duel_tmp matches 1 run scoreboard players set #end_reason duel_tmp 2
execute if score #p2_fall duel_tmp matches 1 run function duel:game/finish
execute if score #p2_fall duel_tmp matches 1 run return 0

# 5) 超时判定（#end_reason = 4）：优先比剩余血量，血量相同比造成伤害，仍相同判平局
execute unless score #elapsed duel_tmp >= #fight_limit duel_tmp run return 0
scoreboard players set #p1_hp duel_tmp 0
scoreboard players set #p2_hp duel_tmp 0
execute as @a[tag=duel_p1] store result score #p1_hp duel_tmp run data get entity @s Health 10
execute as @a[tag=duel_p2] store result score #p2_hp duel_tmp run data get entity @s Health 10
scoreboard players set #win_slot duel_tmp 0
execute if score #p1_hp duel_tmp > #p2_hp duel_tmp run scoreboard players set #win_slot duel_tmp 1
execute if score #p2_hp duel_tmp > #p1_hp duel_tmp run scoreboard players set #win_slot duel_tmp 2
execute if score #win_slot duel_tmp matches 0 as @a[tag=duel_p1] run scoreboard players operation #p1_dmg duel_tmp = @s trace_out
execute if score #win_slot duel_tmp matches 0 as @a[tag=duel_p2] run scoreboard players operation #p2_dmg duel_tmp = @s trace_out
execute if score #win_slot duel_tmp matches 0 if score #p1_dmg duel_tmp > #p2_dmg duel_tmp run scoreboard players set #win_slot duel_tmp 1
execute if score #win_slot duel_tmp matches 0 if score #p2_dmg duel_tmp > #p1_dmg duel_tmp run scoreboard players set #win_slot duel_tmp 2
scoreboard players set #end_reason duel_tmp 4
function duel:game/finish
