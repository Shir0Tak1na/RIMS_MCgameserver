# (macro) 只接受当前 Kit 地图池中的固定地图编号。
$execute if data storage duel:maps active_pool[{id:$(id)}] run scoreboard players set #map_valid duel_tmp 1
