# @s = 挨打的人：这一下的伤害类型是「箭矢」
advancement revoke @s only bridge:trace/cause_projectile
data modify storage bridge:trace cause set value "箭矢"
data modify storage trace:data ctx.kind set value "弹射物"
