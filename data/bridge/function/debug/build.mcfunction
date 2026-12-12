execute unless score state br_state matches 0 run tellraw @s {"text":"[战桥] 先停止对局再重建场地。","color":"red"}
execute unless score state br_state matches 0 run return 0
execute in minecraft:overworld run function bridge:arena/forceload_on
schedule function bridge:debug/build_now 1t
tellraw @s {"text":"[战桥] 正在加载区块，1 tick 后建场。","color":"yellow"}
