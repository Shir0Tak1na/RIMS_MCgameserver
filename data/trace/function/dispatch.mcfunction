# /trigger trace_panel set 1 = 自己的加成明细；2 = 最近一次伤害的完整追溯
execute if score @s trace_panel matches 1 run function trace:panel_self
execute if score @s trace_panel matches 2 run function trace:last with storage trace:data last
scoreboard players set @s trace_panel 0
