# 击杀信息：分配玩家编号、衰减受伤标记、追踪血量变化
execute as @a unless score @s rims_pid matches 1.. run function pubb:killfeed/assign
execute in pubb:arena run execute as @a[scores={kf_hit=1..}] run scoreboard players remove @s kf_hit 1
execute in pubb:arena run execute as @a[scores={kf_hit=0}] run tag @s remove kf_hurt
execute in pubb:arena run execute as @a[scores={kf_recent_k=1..}] run scoreboard players remove @s kf_recent_k 1
execute in pubb:arena run execute as @a[scores={kf_recent_k=0}] run tag @s remove kf_recent_killer
execute as @a run function pubb:killfeed/hp
