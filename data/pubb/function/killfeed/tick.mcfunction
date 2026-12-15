# 击杀信息：分配玩家编号、衰减受伤标记、追踪血量变化
execute as @a unless score @s rims_pid matches 1.. run function pubb:killfeed/assign
# 通用层的编号：老存档里 rims_pid 早就有了，上面那条 assign 不会再跑，于是 trace_id 一直是 0
# （0 意味着「归因不上」，玩家击杀会被当成环境伤害）——这里补一次，和 rims_pid 对齐
execute as @a if score @s rims_pid matches 1.. unless score @s trace_id matches 1.. run scoreboard players operation @s trace_id = @s rims_pid
execute in pubb:arena run execute as @a[scores={kf_hit=1..}] run scoreboard players remove @s kf_hit 1
execute in pubb:arena run execute as @a[scores={kf_hit=0}] run tag @s remove kf_hurt
# 归因窗口过了就把 kf_attacker 一起清掉：否则之后摔落/岩浆/虚空仍然会记到上一个攻击者头上
execute in pubb:arena run execute as @a[scores={kf_hit=0}] run scoreboard players reset @s kf_attacker
execute in pubb:arena run execute as @a[scores={kf_recent_k=1..}] run scoreboard players remove @s kf_recent_k 1
execute in pubb:arena run execute as @a[scores={kf_recent_k=0}] run tag @s remove kf_recent_killer
# 血量 / 掉血采样已经统一到通用层 trace:（见 trace:tick，由 rims:tick 跨维度分发）
