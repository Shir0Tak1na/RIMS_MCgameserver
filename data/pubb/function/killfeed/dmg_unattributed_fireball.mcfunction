data modify storage pubb:kf cause set value "火球"
# 类别：给环境伤害分档（弹射物 / 爆炸 / 持续 …）
data modify storage trace:data ctx.kind set value "弹射物"
advancement revoke @s only pubb:killfeed/dmg_unattributed_fireball
