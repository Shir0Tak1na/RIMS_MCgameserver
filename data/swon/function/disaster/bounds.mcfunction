# 当前世界边界内的方块坐标 [min,max]（边界中心 119.5，直径 #border_target）
# D 为奇数/偶数统一：min = 120 - ceil(D/2)，max = min + D - 1
# 例：D=239 → 0..238；D=216 → 12..227；D=32 → 104..135（不再漏掉 0 格或多出圈外的 239）
scoreboard players operation #hazard_half swon_tmp = #border_target swon_tmp
scoreboard players add #hazard_half swon_tmp 1
scoreboard players operation #hazard_half swon_tmp /= #2 swon_tmp
scoreboard players operation #hazard_min swon_tmp = #120 swon_tmp
scoreboard players operation #hazard_min swon_tmp -= #hazard_half swon_tmp
scoreboard players operation #hazard_max swon_tmp = #hazard_min swon_tmp
scoreboard players operation #hazard_max swon_tmp += #border_target swon_tmp
scoreboard players remove #hazard_max swon_tmp 1
