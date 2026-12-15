# 每 tick：衰减受伤窗口 → 结算攒下的伤害事件 → /trigger 面板
# 跨维度跑（追踪名单靠 tag，不靠维度）
# 受伤窗口：窗口内玩法写的 trace_att 才算这一下的来源，过期就清掉，免得几分钟后的摔落记到上一个攻击者头上
execute as @a[scores={trace_win=1..}] run scoreboard players remove @s trace_win 1
execute as @a[scores={trace_win=0}] run scoreboard players reset @s trace_att
execute as @a[tag=trace_on] run function trace:flush
# 抗性穿透标记用完即清：hit 里已经读过一次，剩下的是「没有结算到」的残留（例如没打 tag 的玩家）
scoreboard players set #bypass trace_vals 0
execute as @a[scores={trace_panel=1..}] run function trace:dispatch
