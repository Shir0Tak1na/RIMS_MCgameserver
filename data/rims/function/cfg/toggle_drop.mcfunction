# 空投开关：1=开 0=地面撒点（先读快照，避免自己把自己改回去）
scoreboard players operation #next rims_cfg = cfg_drop rims_cfg
execute if score #next rims_cfg matches 1 run scoreboard players set cfg_drop rims_cfg 0
execute if score #next rims_cfg matches 0 run scoreboard players set cfg_drop rims_cfg 1
function rims:cfg/loot_menu
