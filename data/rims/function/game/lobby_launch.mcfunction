# 倒计时结束：地图好了就入场，没好就继续等（最多再等 20 秒，之后强制入场）
execute if score #map_ready rims_game matches 1 run function rims:game/lobby_go
execute if score #map_ready rims_game matches 0 run scoreboard players add #wait_extra rims_game 1
execute if score #map_ready rims_game matches 0 run bossbar set phase_barwait name {"text":"- Building -","color":"yellow","bold":true}
execute if score #map_ready rims_game matches 0 if score #wait_extra rims_game matches 1 run tellraw @a {"text":"[Game] 地图还在建，稍等…（最多 20 秒）","color":"yellow"}
execute if score #map_ready rims_game matches 0 if score #wait_extra rims_game matches 400 run tellraw @a {"text":"[Game] 建图超时，强制入场。","color":"red"}
execute if score #map_ready rims_game matches 0 if score #wait_extra rims_game matches 400 run function rims:game/lobby_go
execute if score #map_ready rims_game matches 0 if score #wait_extra rims_game matches ..399 run schedule function rims:game/lobby_tick 1t
