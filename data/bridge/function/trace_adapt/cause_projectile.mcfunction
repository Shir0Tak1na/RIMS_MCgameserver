# @s = 挨打的人：这一下的伤害类型是「箭矢」
advancement revoke @s only bridge:trace/cause_projectile
execute if dimension bridge:arena run data modify storage bridge:trace cause set value "箭矢"
execute if dimension bridge:arena run scoreboard players set @s trace_cause 52
execute if dimension bridge:arena run scoreboard players set @s trace_kind 2
