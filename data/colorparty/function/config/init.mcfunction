execute unless score wait_start cp_cfg matches 1.. run scoreboard players set wait_start cp_cfg 200
execute unless score wait_step cp_cfg matches 0.. run scoreboard players set wait_step cp_cfg 20
execute unless score wait_min cp_cfg matches 1.. run scoreboard players set wait_min cp_cfg 60
execute unless score min_tiles cp_cfg matches 1.. run scoreboard players set min_tiles cp_cfg 8
execute unless score fall_delay cp_cfg matches 1.. run scoreboard players set fall_delay cp_cfg 40
execute unless score round_gap cp_cfg matches 0.. run scoreboard players set round_gap cp_cfg 20
execute unless score pvp cp_cfg matches 0.. run scoreboard players set pvp cp_cfg 0
execute unless score regen_floor cp_cfg matches 0.. run scoreboard players set regen_floor cp_cfg 1
scoreboard players set #20 cp_tmp 20
scoreboard players set #3 cp_tmp 3
scoreboard players set #base_x cp_tmp 2310
scoreboard players set #base_z cp_tmp -30
scoreboard players set #floor_y cp_tmp 200
