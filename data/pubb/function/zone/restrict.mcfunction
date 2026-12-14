
# 每次缩圈前先停掉上一段动画链，避免 cfg_s* > 下一阶段等待时两条 zphase0 并行
# 区域直径必须取奇数：中心在 x+0.5，奇数直径的半宽是 .5，边界才会落在整数方块边界上；偶数直径会留 0.5 格在外面。
# 圈心固定不动，只缩直径，服务器负担最小。
# size_r 记录本次缩圈后的半径，opencase 的空投选点会读它来避免掉到圈外。
#第四阶段的区域限制和参数。
execute if score phase4_time safe_zone matches 0 if score phase3_time safe_zone matches 0 if score phase2_time safe_zone matches 0 if score phase1_time safe_zone matches 0 run function pubb:zone/shrink4
execute if score phase4_time safe_zone matches 0 if score phase3_time safe_zone matches 0 if score phase2_time safe_zone matches 0 if score phase1_time safe_zone matches 0 run function pubb:border/bd4
execute if score phase4_time safe_zone matches 0 if score phase3_time safe_zone matches 0 if score phase2_time safe_zone matches 0 if score phase1_time safe_zone matches 0 run scoreboard players set size_r safe_zone 3
#第三阶段的区域限制和参数。
execute if score phase3_time safe_zone matches 0 if score phase2_time safe_zone matches 0 if score phase1_time safe_zone matches 0 if score phase4_time safe_zone > phase3_time safe_zone run function pubb:zone/shrink3
execute if score phase3_time safe_zone matches 0 if score phase2_time safe_zone matches 0 if score phase1_time safe_zone matches 0 if score phase4_time safe_zone > phase3_time safe_zone run function pubb:border/bd3
execute if score phase3_time safe_zone matches 0 if score phase2_time safe_zone matches 0 if score phase1_time safe_zone matches 0 if score phase4_time safe_zone > phase3_time safe_zone run scoreboard players set size_r safe_zone 19
#第二阶段的区域限制和参数
execute if score phase2_time safe_zone matches 0 if score phase1_time safe_zone matches 0 if score phase3_time safe_zone > phase2_time safe_zone run function pubb:zone/shrink2
execute if score phase2_time safe_zone matches 0 if score phase1_time safe_zone matches 0 if score phase3_time safe_zone > phase2_time safe_zone run function pubb:border/bd2
execute if score phase2_time safe_zone matches 0 if score phase1_time safe_zone matches 0 if score phase3_time safe_zone > phase2_time safe_zone run scoreboard players set size_r safe_zone 49
#第一阶段的区域限制和参数
execute if score phase1_time safe_zone matches 0 if score phase2_time safe_zone > phase1_time safe_zone run function pubb:zone/shrink1
execute if score phase1_time safe_zone matches 0 if score phase2_time safe_zone > phase1_time safe_zone run function pubb:border/bd1
execute if score phase1_time safe_zone matches 0 if score phase2_time safe_zone > phase1_time safe_zone run scoreboard players set size_r safe_zone 74
#注意：缩圈速度必须和phase0的总tick数相当。
