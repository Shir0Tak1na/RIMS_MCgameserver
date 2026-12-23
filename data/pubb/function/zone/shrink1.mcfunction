# 阶段 1 缩圈：时长读 cfg_s1，并同步缓冲条
# cue 3：本次缩圈开始
function rims:music/pubg_shrink
scoreboard players operation #t rims_cfg = cfg_s1 rims_cfg
scoreboard players operation #t rims_cfg *= #20 rims_cfg
scoreboard players operation phase0_time safe_zone = #t rims_cfg
execute store result bossbar phase_bar0 max run scoreboard players get #t rims_cfg
scoreboard players operation #shrink_red safe_zone = #t rims_cfg
scoreboard players operation #shrink_red safe_zone /= #two safe_zone
scoreboard players operation #shrink_red safe_zone /= #two safe_zone
data modify storage pubb:zone/shrink d set value 149
execute store result storage pubb:zone/shrink t int 1 run scoreboard players get #t rims_cfg
function pubb:zone/shrink with storage pubb:zone/shrink
