# @s = 挨打的人：这一下的伤害类型是「摔落」
advancement revoke @s only bridge:trace/cause_fall
data modify storage bridge:trace cause set value "摔落"
data modify storage trace:data ctx.kind set value "摔落"
