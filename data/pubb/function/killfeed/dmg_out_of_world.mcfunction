# 毒圈伤害借道 out_of_world：单独归因为「世界边界」，避免与真实虚空伤害抢同一个 advancement 文案
execute if entity @s[tag=zone_hit] run data modify storage pubb:kf cause set value "世界边界"
execute if entity @s[tag=zone_hit] run scoreboard players set @s trace_cause 34
execute if entity @s[tag=zone_hit] run scoreboard players set @s trace_kind 9
execute unless entity @s[tag=zone_hit] run data modify storage pubb:kf cause set value "虚空"
execute unless entity @s[tag=zone_hit] run scoreboard players set @s trace_cause 33
execute unless entity @s[tag=zone_hit] run scoreboard players set @s trace_kind 8
scoreboard players set @s trace_byp 1
# 虚空和毒圈都源于 out_of_world：原版均 bypasses_resistance，不吃抗性，也不给「原始」估值
advancement revoke @s only pubb:killfeed/dmg_out_of_world
