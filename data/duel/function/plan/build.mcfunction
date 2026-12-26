# rims:plan build 钩子（非宏）：预留区块、清场、从 Kit 对应地图池轮换选图、建图并回调 ready。
execute in duel:arena run function duel:arena/reserve_chunks
execute in duel:arena run function duel:arena/wipe
# 按池选图（池 1：Classic/BuildUHC/Archer 共用；池 2：Sumo 专用）
function duel:maps/pick
scoreboard players set #map_ok duel_tmp 0
scoreboard players set #fall_y duel_tmp 55
function #duel:map/meta
scoreboard players set #build_ok duel_tmp 0
execute in duel:arena run function #duel:map/build
execute if score #map_ok duel_tmp matches 1 if score #build_ok duel_tmp matches 1 run function rims:plan/ready
