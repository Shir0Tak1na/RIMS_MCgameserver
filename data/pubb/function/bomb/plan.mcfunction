# 阶段开始时调用：在本阶段总时长（等待+缩圈）内随机挑一个时刻开始轰炸
# 需要外部先写入 #bomb_win = 本阶段总时长（等待 + 缩圈），随机时刻可以落在缩圈期间
# 安全区小于 25x25 时不排轰炸
execute in pubb:arena run execute store result score #bomb_wd safe_zone run worldborder get
execute if score #bomb_wd safe_zone matches ..24 run function pubb:bomb/cancel
execute if score #bomb_wd safe_zone matches ..24 run return 0
scoreboard players set #bomb_state safe_zone 0
scoreboard players operation #bomb_span safe_zone = #bomb_win safe_zone
scoreboard players remove #bomb_span safe_zone 700
execute if score #bomb_span safe_zone matches ..0 run scoreboard players set #bomb_span safe_zone 0
execute store result score #bomb_cd safe_zone run random value 0..1000
scoreboard players operation #bomb_cd safe_zone *= #bomb_span safe_zone
# #1000 只在 bomb_mark 里初始化过；bomb_plan 先跑时必须自己补上，否则除法运行时找不到分数，cd 会保持成 random*span 的巨大值
scoreboard players set #1000 safe_zone 1000
scoreboard players operation #bomb_cd safe_zone /= #1000 safe_zone
scoreboard players add #bomb_cd safe_zone 20
scoreboard players set #bomb_state safe_zone 1
