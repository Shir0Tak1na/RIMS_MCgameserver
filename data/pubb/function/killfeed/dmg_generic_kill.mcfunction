data modify storage pubb:kf cause set value "致命伤害"
scoreboard players set @s trace_cause 20
scoreboard players set @s trace_kind 10
scoreboard players set @s trace_byp 1
# 这一种在原版属于 bypasses_resistance：告诉 trace 别给抗性打折
advancement revoke @s only pubb:killfeed/dmg_generic_kill
