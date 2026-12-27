# 每 10 tick 刷新 HUD（仅在 PUBB 进行中刷新，空闲时不占用侧栏也不刷世界边界查询）
# 自愈：万一 load 里那次 setup 没成功（例如建板被拒），tick 循环里补一次
execute unless score #hud_init rims_game matches 1 run function pubb:hud/setup
execute unless score #hud_init rims_game matches 1 run scoreboard players set #hud_init rims_game 1
execute unless score state rims_game matches 1..7 run return 0

scoreboard players add #hud_t rims_game 1
execute if score #hud_t rims_game matches 10.. run function pubb:hud/update
execute if score #hud_t rims_game matches 10.. run scoreboard players set #hud_t rims_game 0
