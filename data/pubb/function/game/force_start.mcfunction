# 手动跳过等待直接入场（排查用）： /function pubb:game/force_start
# 先把开场计划槽放掉，否则大厅进度条还会继续按计划走
function rims:plan/release
tellraw @a {"text":"[Game] 手动强制入场。","color":"gold"}
scoreboard players set state rims_game 2
function pubb:hud/acquire
scoreboard players set #map_ready rims_game 1
function pubb:game/lobby_go
