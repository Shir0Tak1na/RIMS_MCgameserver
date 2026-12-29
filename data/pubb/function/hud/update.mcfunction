# 每 10 tick 刷新四行
scoreboard players set #20 rims_game 20

scoreboard players operation 阶段 rims_hud = state rims_game

# #hud_src 由当前正在跑的 zonez 阶段函数写入，据此选计时器（不再靠"谁大于 0"猜）
scoreboard players set #v_ticks rims_game 0
execute if score #hud_src rims_game matches 1 unless score #border_on rims_game matches 1 run scoreboard players set #hud_src rims_game 0
execute if score #hud_src rims_game matches 1 run scoreboard players operation #v_ticks rims_game = phasepre_time safe_zone
execute if score #hud_src rims_game matches 2 run scoreboard players operation #v_ticks rims_game = phase1_time safe_zone
execute if score #hud_src rims_game matches 3 run scoreboard players operation #v_ticks rims_game = phase2_time safe_zone
execute if score #hud_src rims_game matches 4 run scoreboard players operation #v_ticks rims_game = phase3_time safe_zone
execute if score #hud_src rims_game matches 5 run scoreboard players operation #v_ticks rims_game = phase4_time safe_zone
execute if score #hud_src rims_game matches 6 run scoreboard players operation #v_ticks rims_game = phase0_time safe_zone
execute if score #hud_src rims_game matches 7 run scoreboard players operation #v_ticks rims_game = phasebare_time safe_zone

scoreboard players operation #v_time rims_game = #v_ticks rims_game
execute if score #v_time rims_game matches 1.. run scoreboard players operation #v_time rims_game /= #20 rims_game
scoreboard players operation 剩余 rims_hud = #v_time rims_game

scoreboard players set #v_alive rims_game 0
execute if score alive rims_game matches 0.. run scoreboard players operation #v_alive rims_game = alive rims_game
scoreboard players operation 存活 rims_hud = #v_alive rims_game

execute if score #z_s zone_state matches 1.. run scoreboard players operation 边界 rims_hud = #z_s zone_state
execute if score #z_s zone_state matches 1.. run scoreboard players operation 边界 rims_hud /= #c1000 zone_calc
