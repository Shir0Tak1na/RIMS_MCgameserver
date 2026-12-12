execute unless score state cp_state matches 0 run tellraw @s {"text":"[色盲派对] 先停止对局再重建场地。","color":"red"}
execute unless score state cp_state matches 0 run return 0
execute in minecraft:overworld run function colorparty:arena/forceload_on
schedule function colorparty:debug/build_now 1t
tellraw @s {"text":"[色盲派对] 正在加载区块，1 tick 后生成地板。","color":"yellow"}
