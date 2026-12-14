# 空投落地后 15~30 秒触发一次轰炸（只在对局内；已有轰炸在排/进行中就不重复排）
execute in pubb:arena run execute store result score #bomb_wd safe_zone run worldborder get
execute if score #bomb_wd safe_zone matches ..24 run function pubb:bomb/cancel
execute if score #bomb_wd safe_zone matches ..24 run return 0
execute unless score #match_live rims_game matches 1 run return 0
execute if score #bomb_done safe_zone matches 1 run return 0
execute if score #bomb_state safe_zone matches 1..3 run return 0
execute store result score #bomb_cd safe_zone run random value 300..600
scoreboard players set #bomb_state safe_zone 1
