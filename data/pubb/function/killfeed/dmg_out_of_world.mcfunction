data modify storage pubb:kf cause set value "虚空"
# 类别：给环境伤害分档（弹射物 / 爆炸 / 持续 …）
data modify storage trace:data ctx.kind set value "虚空"
# 这一种在原版属于 bypasses_resistance：告诉 trace 别给抗性打折
scoreboard players set #bypass trace_vals 1
advancement revoke @s only pubb:killfeed/dmg_out_of_world
