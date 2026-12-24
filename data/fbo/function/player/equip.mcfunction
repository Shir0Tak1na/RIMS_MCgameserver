# FBO 初始装备：击退 I 木棍、冲击 II 且无法破坏的弓、一组可放置且约 5 秒后消失的白色羊毛、效率 V 且无法破坏的剪刀。
# 木棍/弓/羊毛/剪刀都带 fbo_kit 物品标记，供 kit/refill_one 精确检查；抗性只防止意外死亡。
# 发光让所有存活参赛者隔着方块也能看见彼此；to_top 复活会再次调用本函数补回发光。
# 饱和从开局起无限时长保留；to_top 复活再次调用本函数时也会补回持续饱和。
loot give @s loot fbo:kit/stick
loot give @s loot fbo:kit/bow
loot give @s loot fbo:kit/wool
loot give @s loot fbo:kit/shears
effect give @s minecraft:resistance infinite 4 true
effect give @s minecraft:glowing infinite 0 true
effect give @s minecraft:saturation infinite 0 true
