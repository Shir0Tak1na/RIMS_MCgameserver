# 安全还原：先加载战场与备份区区块，1 tick 后再 clone，最后撤 forceload
execute unless score state br_state matches 0 run tellraw @s {"text":"[战桥] 对局进行中不能手动还原，先 /function bridge:stop。","color":"red"}
execute unless score state br_state matches 0 run return 0
execute in minecraft:overworld run function bridge:arena/forceload_on
schedule function bridge:debug/restore_now 1t
tellraw @s {"text":"[战桥] 正在加载区块，1 tick 后还原场地。","color":"yellow"}
