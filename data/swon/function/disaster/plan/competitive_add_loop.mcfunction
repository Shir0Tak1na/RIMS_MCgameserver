execute if score #add_roll swon_tmp <= cfg_extra swon_cfg run function swon:disaster/plan/choose_add_persistent
execute if score #add_roll swon_tmp <= cfg_extra swon_cfg run scoreboard players add #add_roll swon_tmp 1
execute if score #add_roll swon_tmp <= cfg_extra swon_cfg run function swon:disaster/plan/competitive_add_loop
