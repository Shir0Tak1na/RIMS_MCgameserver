# @s = 挨打的人：这一下的伤害类型是「摔落」
advancement revoke @s only bridge:trace/cause_fall
execute if dimension bridge:arena run data modify storage bridge:trace cause set value "摔落"
execute if dimension bridge:arena run scoreboard players set @s trace_cause 11
execute if dimension bridge:arena run scoreboard players set @s trace_kind 4
