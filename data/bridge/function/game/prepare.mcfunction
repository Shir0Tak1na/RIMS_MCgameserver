# 准备：先 forceload，等 1 tick 让区块真正加载，再建场（RIMS mapgen 同样做法）
schedule clear bridge:debug/build_now
scoreboard players set state br_state 1
scoreboard players set #build_wait br_tmp 1
execute in bridge:arena run worldborder center 0 0
execute in bridge:arena run worldborder set 10000000
function bridge:arena/forceload_on
title @a actionbar {"text":"LOADING","color":"gold","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"正在加载战场…","color":"gray"}]}
