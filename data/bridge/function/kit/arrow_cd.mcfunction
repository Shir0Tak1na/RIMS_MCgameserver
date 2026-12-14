# 按「离目标还差几支」算出下段补箭冷却：arrow_base - 缺失数 × arrow_step，夹到 arrow_min
# 例（目标 3 支）：0 支 9 秒、1 支 11 秒、2 支 13 秒、3 支 15 秒
scoreboard players operation #arw_gap br_tmp = arrow_max br_cfg
scoreboard players operation #arw_gap br_tmp -= @s br_arrows
execute if score #arw_gap br_tmp matches ..0 run scoreboard players set #arw_gap br_tmp 0
scoreboard players operation #arw_cut br_tmp = #arw_gap br_tmp
scoreboard players operation #arw_cut br_tmp *= arrow_step br_cfg
scoreboard players operation @s br_arrow = arrow_base br_cfg
scoreboard players operation @s br_arrow -= #arw_cut br_tmp
execute if score @s br_arrow < arrow_min br_cfg run scoreboard players operation @s br_arrow = arrow_min br_cfg
