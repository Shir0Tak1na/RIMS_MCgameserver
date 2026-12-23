# 等场地钩子（PUBB）：倒计时归零但地图还没好，继续等；建图失败则不再强推
scoreboard players operation lobby_time rims_game = plan_timer rims_plan
scoreboard players add #wait_extra rims_game 1
bossbar set phase_barwait name {"text":"- Building -","color":"yellow","bold":true}
execute if score plan_hold rims_plan matches 1 run tellraw @a {"text":"[Game] 地图还在建，稍等…（最多 20 秒）","color":"yellow"}
execute if score plan_hold rims_plan matches 1 if score #map_failed rims_game matches 1 run tellraw @a {"text":"[Game] 建图失败，已停止自动入场；请用 /function pubb:diag 查看后重新开局。","color":"red"}
execute if score #map_failed rims_game matches 1 run scoreboard players set plan_hold_stop rims_plan 1
