# @s = 挨打的人：这一下的伤害类型是「近战」
advancement revoke @s only bridge:trace/cause_melee
execute if dimension bridge:arena run data modify storage bridge:trace cause set value "近战"
execute if dimension bridge:arena run scoreboard players set @s trace_cause 35
execute if dimension bridge:arena run scoreboard players set @s trace_kind 1
