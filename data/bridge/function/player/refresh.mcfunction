# 把玩家状态拉满：清空药水效果、补满血量、饱食度与饱和度
# 只用在「开局出生 / 复活 / 每次进球复位」这三个时机，不要每 tick 调
# 血量：instant_health 振幅 4 → 治疗量远超 20 点上限，会被夹到最大值
# 饱食度：saturation 振幅 19 → eat(20, 1.0)，同样夹到 20 点满格（饱和度一并补上）
effect clear @s
effect give @s minecraft:instant_health 1 4 true
effect give @s minecraft:saturation 1 19 true
# 清完效果再贴全程增益（抗性提升 III，持续到比赛结束）
function bridge:player/match_buffs
