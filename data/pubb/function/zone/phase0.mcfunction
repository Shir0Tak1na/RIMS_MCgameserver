# 终局面板接管时（hud_src=7）直接退出，避免和 phase_bare 抢显示
execute if score #hud_src rims_game matches 7 run return 0
scoreboard players set #hud_src rims_game 6
bossbar set phase_bar1 visible false
bossbar set phase_bar2 visible false
bossbar set phase_bar3 visible false
bossbar set phase_bar4 visible false
bossbar set phase_bar0 visible true
bossbar set phase_bar0 players @a
scoreboard players remove phase0_time safe_zone 1
# 本次缩圈跑完（phase0_time 归零）就停缩圈曲：只在缩圈环节播放
execute if score phase0_time safe_zone matches 0 run function rims:music/stop
execute if score phase0_time safe_zone > #shrink_red safe_zone run bossbar set phase_bar0 color blue
execute if score phase0_time safe_zone <= #shrink_red safe_zone run bossbar set phase_bar0 color red
# 缩圈进度由 phase_bar0 bossbar 显示，不再占用 actionbar 提示位
# 缩圈跑完才接力下一阶段：保证「阶段等待 = 圈不动」的语义
# 用「后面哪一段的等待计时还没开始」判断刚跑完的是哪一段缩圈
# 第 0 段（479→239）也走这里：缩圈跑完才进阶段1，保证「阶段等待 = 圈不动」的语义
execute if score phase0_time safe_zone matches 0 if score phase1_time safe_zone matches 1.. run schedule function pubb:zone/phase1 1t
execute if score phase0_time safe_zone matches 0 if score phase1_time safe_zone matches 0 if score phase2_time safe_zone matches 1.. run schedule function pubb:zone/phase2 1t
execute if score phase0_time safe_zone matches 0 if score phase1_time safe_zone matches 0 if score phase2_time safe_zone matches 0 if score phase3_time safe_zone matches 1.. run schedule function pubb:zone/phase3 1t
execute if score phase0_time safe_zone matches 0 if score phase1_time safe_zone matches 0 if score phase2_time safe_zone matches 0 if score phase3_time safe_zone matches 0 if score phase4_time safe_zone matches 1.. run schedule function pubb:zone/phase4 1t
execute if score phase0_time safe_zone matches 0 run bossbar set phase_bar0 visible false
execute if score phase0_time safe_zone matches 1.. run schedule function pubb:zone/phase0 1t
