# @s = 挨打的人：这一下的伤害类型是「摔落」
advancement revoke @s only bridge:trace/cause_fall
data modify storage bridge:trace cause set value "摔落"
scoreboard players set @s trace_cause 11
scoreboard players set @s trace_kind 4
