scoreboard players set state cp_state 2
scoreboard players set #countdown cp_tmp 60
scoreboard players set round cp_round 0
function colorparty:ui/setup
# 入场：倒计时开始这一 tick 才把人从主世界拉进场地维度，直接落到棋盘中央（地板 y200，站立 y201）
execute in minecraft:overworld as @a[tag=cp_joined] run execute in colorparty:arena run tp @s 0.5 201 0.5 180 0
title @a subtitle {"text":"准备入场","color":"gray"}
title @a title {"text":"3","color":"aqua","bold":true}
