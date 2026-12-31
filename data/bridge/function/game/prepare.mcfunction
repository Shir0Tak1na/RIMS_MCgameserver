# 准备：先 forceload，等 1 tick 让区块真正加载，再建场（RIMS mapgen 同样做法）
schedule clear bridge:debug/build_now
scoreboard players set state br_state 1
# 每局递增 session；在线预选者刷新到新 session，离线旧标签保持旧值并在重连时被清理。
scoreboard players add #br_session rims_roster 1
# 预选队员的队标跨局保留，但上一局的对局内临时标签（存活/复活/计分/观战）必须先清掉
tag @a[tag=br_red] remove br_alive
tag @a[tag=br_red] remove br_respawning
tag @a[tag=br_red] remove br_scored
tag @a[tag=br_red] remove br_spec
tag @a[tag=br_red] remove br_need
tag @a[tag=br_blue] remove br_alive
tag @a[tag=br_blue] remove br_respawning
tag @a[tag=br_blue] remove br_scored
tag @a[tag=br_blue] remove br_spec
tag @a[tag=br_blue] remove br_need
execute as @a[tag=br_red] run scoreboard players operation @s rims_roster = #br_session rims_roster
execute as @a[tag=br_blue] run scoreboard players operation @s rims_roster = #br_session rims_roster
function bridge:cleanup_stale
scoreboard players set #build_wait br_tmp 1
execute in bridge:arena run worldborder center 0 0
execute in bridge:arena run worldborder set 10000000
function bridge:arena/forceload_on
title @a actionbar {"text":"LOADING","color":"gold","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"正在加载战场…","color":"gray"}]}
