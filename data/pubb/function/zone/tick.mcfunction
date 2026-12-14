# 实时更新进度条：按「一局进行中」驱动，不再依赖圈心标记（标记丢失时进度条也不会整条失效）
# 3 空投 / 4 对局 / 5 终局 / 6 结算 / 7 死斗
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_barpre value run scoreboard players get phasepre_time safe_zone
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_bar0 value run scoreboard players get phase0_time safe_zone
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_bar1 value run scoreboard players get phase1_time safe_zone
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_bar2 value run scoreboard players get phase2_time safe_zone
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_bar3 value run scoreboard players get phase3_time safe_zone
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_bar4 value run scoreboard players get phase4_time safe_zone
