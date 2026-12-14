# 战桥全程增益：抗性提升 I（/effect 的 amplifier 从 0 起算，I = 0），时长 infinite
# 「持续到比赛结束」：死亡、进球复位、入场这些会触发 effect clear 的时机之后都要重新贴一次
# 离场（player/to_lobby）的 effect clear 会自动把它摘掉，不需要额外清理
effect give @s minecraft:resistance infinite 0 true
