# 手动跳过等待直接入场（排查用）： /function pubb:game/force_start
tellraw @a {"text":"[Game] 手动强制入场。","color":"gold"}
scoreboard players set state rims_game 2
scoreboard players set #map_ready rims_game 1
function pubb:game/lobby_go
