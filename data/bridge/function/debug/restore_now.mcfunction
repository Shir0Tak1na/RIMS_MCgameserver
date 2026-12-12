# 由 debug/restore 在 forceload 后 1 tick 调用
execute in minecraft:overworld run function bridge:arena/restore
execute in minecraft:overworld run function bridge:arena/forceload_off
tellraw @s {"text":"[战桥] 场地已还原。","color":"green"}
