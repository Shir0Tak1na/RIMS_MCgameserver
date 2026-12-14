# 由 debug/restore 在 forceload 后 1 tick 调用
execute unless score #ready br_tmp matches 1 run tellraw @s {"text":"[战桥] 没有可用备份：先跑一次 bridge:debug/build。","color":"red"}
execute in minecraft:overworld run function bridge:arena/restore
execute in minecraft:overworld run function bridge:arena/forceload_off
execute if score #ready br_tmp matches 1 run tellraw @s {"text":"[战桥] 场地已还原。","color":"green"}
