# 分 tick 清场完成后的建图步骤：按 Kit 对应地图池轮换选图、执行 #duel:map/meta 与 #duel:map/build，成功后回调 ready。
function duel:maps/pick
scoreboard players set #map_ok duel_tmp 0
scoreboard players set #fall_y duel_tmp 55
function #duel:map/meta
scoreboard players set #build_ok duel_tmp 0
execute in duel:arena run function #duel:map/build
execute if score #map_ok duel_tmp matches 1 if score #build_ok duel_tmp matches 1 run function rims:plan/ready
