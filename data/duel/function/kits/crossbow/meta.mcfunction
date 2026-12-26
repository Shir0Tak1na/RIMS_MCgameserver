# Kit 5：Crossbow（PUBB 诸葛连弩单挑，共用竞技场池，10 分钟强制平局）
execute unless score #kit duel_tmp matches 5 run return 0
scoreboard players set #kit_ok duel_tmp 1
scoreboard players set #map_pool duel_tmp 1
scoreboard players set #kit_fight_sec duel_tmp 600
scoreboard players set #kit_force_draw duel_tmp 1
data modify storage duel:data kit_name set value "Crossbow"
