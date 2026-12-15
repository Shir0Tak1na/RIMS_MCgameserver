# @s = 挨打的人：这一下的伤害类型是「近战」
advancement revoke @s only bridge:trace/cause_melee
data modify storage bridge:trace cause set value "近战"
data modify storage trace:data ctx.kind set value "近战"
