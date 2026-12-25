# mode 2（含 start/test）直开：保留原来的全体生存/冒险入列行为，不经过报名名单
execute as @a[gamemode=adventure] run function colorparty:player/join
execute as @a[gamemode=survival] run function colorparty:player/join
execute in minecraft:overworld run tp @a[tag=cp_joined] -361 92 -307 180 0
setworldspawn -361 92 -307
execute if score pvp cp_cfg matches 1 run gamerule pvp true
execute if score pvp cp_cfg matches 0 run gamerule pvp false
title @a subtitle {"text":"正在加载场地…","color":"gray"}
title @a title {"text":"LOADING","color":"aqua","bold":true}
