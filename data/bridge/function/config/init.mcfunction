# 只在缺失时写入默认值，/reload 不覆盖服主调参
execute unless score target_goals br_cfg matches 0.. run scoreboard players set target_goals br_cfg 5
execute unless score time_limit br_cfg matches 0.. run scoreboard players set time_limit br_cfg 600
execute unless score respawn_delay br_cfg matches 1.. run scoreboard players set respawn_delay br_cfg 60
execute unless score restore_goal br_cfg matches 0.. run scoreboard players set restore_goal br_cfg 1
execute unless score arrow_regen br_cfg matches 1.. run scoreboard players set arrow_regen br_cfg 70
execute unless score dc_grace br_cfg matches 1.. run scoreboard players set dc_grace br_cfg 200
execute if score target_goals br_cfg matches 0 if score time_limit br_cfg matches 0 run scoreboard players set target_goals br_cfg 5
