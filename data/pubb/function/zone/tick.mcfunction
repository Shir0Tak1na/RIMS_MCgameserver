# PUBB 毒圈总调度（由 rims:tick 在 pubb:arena 每 tick 调用）
# 顺序固定：区域/缩圈更新 → 暴露与伤害结算 → 显示刷新；同一 tick 内判定读取刚更新的权威值。
execute if score #z_init zone_state matches 1 run function pubb:zone/shrink/tick
execute if score #z_run zone_state matches 1 run function pubb:zone/damage/tick
execute if score #z_run zone_state matches 1 run function pubb:zone/display/tick

# 兼容旧 HUD 的倒计时进度条（仅界面显示，不参与区域计算）
# 3 空投 / 4 对局 / 5 终局 / 6 结算 / 7 死斗
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_barpre value run scoreboard players get phasepre_time safe_zone
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_bar0 value run scoreboard players get phase0_time safe_zone
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_bar1 value run scoreboard players get phase1_time safe_zone
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_bar2 value run scoreboard players get phase2_time safe_zone
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_bar3 value run scoreboard players get phase3_time safe_zone
execute in pubb:arena run execute if score state rims_game matches 3..7 store result bossbar phase_bar4 value run scoreboard players get phase4_time safe_zone
