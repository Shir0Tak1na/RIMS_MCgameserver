tellraw @a {"text":"──────── R.I.M.S. 设置 ────────","color":"gold","bold":true}
tellraw @a {"text":"选择要调整的分类：","color":"gray"}
tellraw @a {"text":"[开局与阶段] ","color":"aqua","click_event":{"action":"run_command","command":"/function rims:cfg/menu_time"}}
tellraw @a {"text":"[缩圈与毒圈] ","color":"aqua","click_event":{"action":"run_command","command":"/function rims:cfg/menu_border"}}
tellraw @a {"text":"[物资与空投] ","color":"aqua","click_event":{"action":"run_command","command":"/function rims:cfg/loot_menu"}}
tellraw @a {"text":"[查看当前设置] ","color":"aqua","click_event":{"action":"run_command","command":"/function rims:cfg/dump"}}
tellraw @a {"text":"[恢复默认]","color":"aqua","click_event":{"action":"run_command","command":"/function rims:cfg/defaults"}}
