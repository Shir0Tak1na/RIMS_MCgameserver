# 6:3:1 → 5:4:1 → 7:2:1 → 6:3:1
scoreboard players operation #tier_next rims_cfg = cfg_tier1 rims_cfg
execute if score #tier_next rims_cfg matches 60 run scoreboard players set cfg_tier1 rims_cfg 50
execute if score #tier_next rims_cfg matches 50 run scoreboard players set cfg_tier1 rims_cfg 70
execute if score #tier_next rims_cfg matches 70 run scoreboard players set cfg_tier1 rims_cfg 60
scoreboard players set cfg_tier2 rims_cfg 90
function rims:cfg/clamp
function rims:cfg/loot_menu
