# 准备：先 forceload，等 1 tick 让区块加载，再建场/生成（同 RIMS mapgen 的两段式）
schedule clear colorparty:debug/build_now
scoreboard players set state cp_state 1
scoreboard players set #debug cp_tmp 0
scoreboard players set #build_wait cp_tmp 1
execute in colorparty:arena run worldborder center 0 0
execute in colorparty:arena run worldborder set 10000000
function colorparty:arena/forceload_on
execute as @a[gamemode=!spectator] run function colorparty:player/join
execute if score pvp cp_cfg matches 1 run gamerule pvp true
execute if score pvp cp_cfg matches 0 run gamerule pvp false
title @a subtitle {"text":"正在加载场地…","color":"gray"}
title @a title {"text":"LOADING","color":"aqua","bold":true}
