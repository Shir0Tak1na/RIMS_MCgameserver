data modify storage pubb:kf cause set value "火焰"
# 类别：给环境伤害分档（弹射物 / 爆炸 / 持续 …）
data modify storage trace:data ctx.kind set value "火焰"
advancement revoke @s only pubb:killfeed/dmg_in_fire
