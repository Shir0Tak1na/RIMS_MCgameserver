# 街机附加刑：与竞技同样的持续时长（X 阶段），避免永久累积
data modify storage swon:runtime roll set value {max:19,cat:"add",expires:1}
scoreboard players operation #add_expire swon_tmp = #phase swon_phase
scoreboard players operation #add_expire swon_tmp += cfg_x swon_cfg
scoreboard players remove #add_expire swon_tmp 1
execute store result storage swon:runtime roll.expires int 1 run scoreboard players get #add_expire swon_tmp
function swon:disaster/plan/choose with storage swon:runtime roll
