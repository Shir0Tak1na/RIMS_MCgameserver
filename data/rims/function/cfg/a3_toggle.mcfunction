scoreboard players operation #next rims_cfg = cfg_a3on rims_cfg
execute if score #next rims_cfg matches 1 run scoreboard players set cfg_a3on rims_cfg 0
execute if score #next rims_cfg matches 0 run scoreboard players set cfg_a3on rims_cfg 1
function rims:cfg/loot_menu
