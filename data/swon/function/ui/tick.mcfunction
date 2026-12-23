# 每 5 tick 刷一次进度条与侧栏灾害列表
scoreboard players add #ui_a swon_tmp 1
execute if score #ui_a swon_tmp matches 5.. run scoreboard players set #ui_a swon_tmp 0
execute if score #ui_a swon_tmp matches 0 run function swon:ui/update
