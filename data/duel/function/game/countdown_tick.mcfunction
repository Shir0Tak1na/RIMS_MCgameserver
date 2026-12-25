# 开战前 3 秒冻结倒计时（60 tick）：每 tick 锁位在 A/B 出生点，3-2-1-开战！
# 倒计时期间若有选手掉线直接判负收场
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

execute if score #countdown duel_tmp matches 60 as @a[tag=duel_fighter] run title @s title {"text":"3","color":"yellow","bold":true}
execute if score #countdown duel_tmp matches 60 as @a[tag=duel_fighter] run title @s subtitle {"text":"准备开战...","color":"gray"}
execute if score #countdown duel_tmp matches 40 as @a[tag=duel_fighter] run title @s title {"text":"2","color":"gold","bold":true}
execute if score #countdown duel_tmp matches 20 as @a[tag=duel_fighter] run title @s title {"text":"1","color":"red","bold":true}
# 冻结期间保持在出生点并给短暂无敌防抢跑
execute as @a[tag=duel_p1] in duel:arena run function #duel:map/spawn_a
execute as @a[tag=duel_p2] in duel:arena run function #duel:map/spawn_b
execute as @a[tag=duel_fighter] run effect give @s minecraft:resistance 1 4 true
scoreboard players remove #countdown duel_tmp 1
execute if score #countdown duel_tmp matches 1.. run return 0
# 倒计时归零：清无敌、同步开战瞬间血量快照（避免开局补血计入回复量）、正式开战！
execute as @a[tag=duel_fighter] run effect clear @s minecraft:resistance
execute as @a[tag=duel_fighter] store result score @s duel_hp_last run data get entity @s Health 10
execute as @a[tag=duel_fighter] run scoreboard players set @s duel_heal 0
execute as @a[tag=duel_fighter] run scoreboard players set @s duel_death 0
execute as @a[tag=duel_fighter] run title @s title {"text":"FIGHT!","color":"green","bold":true}
execute as @a[tag=duel_fighter] run title @s subtitle {"text":"全力击倒对手！","color":"yellow"}
scoreboard players set #state duel_state 3
