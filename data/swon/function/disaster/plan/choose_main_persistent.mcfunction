# 竞技主刑：持续 X 阶段（cfg_x），不是整局；否则每 X 阶段叠一条、侧栏越堆越多
data modify storage swon:runtime roll set value {max:11,cat:"main",expires:1}
scoreboard players operation #main_expire swon_tmp = #phase swon_phase
scoreboard players operation #main_expire swon_tmp += cfg_x swon_cfg
scoreboard players remove #main_expire swon_tmp 1
execute store result storage swon:runtime roll.expires int 1 run scoreboard players get #main_expire swon_tmp
function swon:disaster/plan/choose with storage swon:runtime roll
