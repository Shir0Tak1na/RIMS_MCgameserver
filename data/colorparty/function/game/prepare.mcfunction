# 准备：先 forceload，等 1 tick 让区块加载，再建场/生成（同 RIMS mapgen 的两段式）
schedule clear colorparty:debug/build_now
scoreboard players set state cp_state 1
scoreboard players set #debug cp_tmp 0
scoreboard players set #build_wait cp_tmp 1
execute in colorparty:arena run worldborder center 0 0
execute in colorparty:arena run worldborder set 10000000
function colorparty:arena/forceload_on
# 先 adventure 再 survival（join 会把生存切冒险），避免同一个人被 join 两次；创造/旁观不参赛
execute as @a[gamemode=adventure] run function colorparty:player/join
execute as @a[gamemode=survival] run function colorparty:player/join
# 大厅等待（对齐 PUBB）：入列的人先回等待区；倒计时结束由 round/first 的 tp_random 送进棋盘
execute in minecraft:overworld run tp @a[tag=cp_joined] -361 92 -307 180 0
setworldspawn -361 92 -307
execute if score pvp cp_cfg matches 1 run gamerule pvp true
execute if score pvp cp_cfg matches 0 run gamerule pvp false
title @a subtitle {"text":"正在加载场地…","color":"gray"}
title @a title {"text":"LOADING","color":"aqua","bold":true}
