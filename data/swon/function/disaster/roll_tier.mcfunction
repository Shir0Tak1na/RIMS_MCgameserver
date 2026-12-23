# 按配置权重抽一次等级，结果写 swon:runtime plan.tier。
# 权重默认 [6,3,1]，对应 I/II/III = 60%/30%/10%。
scoreboard players operation #tier_total swon_tmp = cfg_tier1 swon_cfg
scoreboard players operation #tier_total swon_tmp += cfg_tier2 swon_cfg
scoreboard players operation #tier_total swon_tmp += cfg_tier3 swon_cfg
execute if score #tier_total swon_tmp matches ..0 run return 0
execute store result storage swon:runtime roll.max int 1 run scoreboard players get #tier_total swon_tmp
function swon:disaster/random_tier with storage swon:runtime roll
execute store result score #tier_draw swon_tmp run data get storage swon:runtime roll.draw 1
scoreboard players set #tier swon_tmp 3
execute if score #tier_draw swon_tmp <= cfg_tier1 swon_cfg run scoreboard players set #tier swon_tmp 1
scoreboard players operation #tier_cut swon_tmp = cfg_tier1 swon_cfg
scoreboard players operation #tier_cut swon_tmp += cfg_tier2 swon_cfg
execute if score #tier_draw swon_tmp > cfg_tier1 swon_cfg if score #tier_draw swon_tmp <= #tier_cut swon_tmp run scoreboard players set #tier swon_tmp 2
data modify storage swon:runtime plan.tier set value 1
execute store result storage swon:runtime plan.tier int 1 run scoreboard players get #tier swon_tmp
