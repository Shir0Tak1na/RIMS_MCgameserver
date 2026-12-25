# rims:plan build 钩子（非宏）：预留区块、清场、按 Kit 对应地图池建图并回调 ready。
execute in duel:arena run function duel:arena/reserve_chunks
execute in duel:arena run function duel:arena/wipe
# 按地图池选图（M1：池 1=基础封闭竞技场，池 2=Sumo 悬浮台；M4 接入多图轮换）
scoreboard players set #map duel_tmp 1
execute if score #map_pool duel_tmp matches 2 run scoreboard players set #map duel_tmp 2
scoreboard players set #map_ok duel_tmp 0
scoreboard players set #fall_y duel_tmp 55
function #duel:map/meta
scoreboard players set #build_ok duel_tmp 0
execute in duel:arena run function #duel:map/build
execute if score #map_ok duel_tmp matches 1 if score #build_ok duel_tmp matches 1 run function rims:plan/ready
