# @s = 挨打的人：这一下的伤害类型是「近战」
advancement revoke @s only bridge:trace/cause_melee
data modify storage bridge:trace cause set value "近战"
scoreboard players set @s trace_cause 35
scoreboard players set @s trace_kind 1
