# 实时更新进度条指令组
# 没有在跑（中心标记不存在）时直接跳过，避免计分板/bossbar 未初始化时每 tick 报错刷屏
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=zonez_centre,limit=1] store result bossbar phase_barpre value run scoreboard players get phasepre_time safe_zone
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=zonez_centre,limit=1] store result bossbar phase_bar0 value run scoreboard players get phase0_time safe_zone
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=zonez_centre,limit=1] store result bossbar phase_bar1 value run scoreboard players get phase1_time safe_zone
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=zonez_centre,limit=1] store result bossbar phase_bar2 value run scoreboard players get phase2_time safe_zone
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=zonez_centre,limit=1] store result bossbar phase_bar3 value run scoreboard players get phase3_time safe_zone
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=zonez_centre,limit=1] store result bossbar phase_bar4 value run scoreboard players get phase4_time safe_zone
