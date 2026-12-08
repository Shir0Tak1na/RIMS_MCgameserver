# 每 10 tick 刷新 HUD
# 自愈：万一 load 里那次 setup 没成功（例如建板被拒），tick 循环里补一次
execute unless score #hud_init rims_game matches 1 run function rims:hud/setup
execute unless score #hud_init rims_game matches 1 run scoreboard players set #hud_init rims_game 1

scoreboard players add #hud_t rims_game 1
execute if score #hud_t rims_game matches 10.. run function rims:hud/update
execute if score #hud_t rims_game matches 10.. run scoreboard players set #hud_t rims_game 0
