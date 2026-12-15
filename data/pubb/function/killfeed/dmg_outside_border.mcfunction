data modify storage pubb:kf cause set value "世界边界"
# 类别：给环境伤害分档（弹射物 / 爆炸 / 持续 …）
data modify storage trace:data ctx.kind set value "边界"
advancement revoke @s only pubb:killfeed/dmg_outside_border
