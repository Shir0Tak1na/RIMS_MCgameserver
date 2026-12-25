# FBO MapGen 模块 pillars | 四柱竞技场（权重 40）：经典 49×49 平台 + 四角 5×5 贯通缺口 + 四根 3×3×2 掩体柱。
# 整图模块必须只在 fbo:arena 执行；y63..64 为台面，8 个出生坐标 (y65) 必须保持实心。
fill -24 63 -24 24 63 24 minecraft:deepslate_tiles
fill -24 64 -24 24 64 24 minecraft:polished_andesite
fill -21 64 -21 21 64 21 minecraft:smooth_quartz
fill -2 64 -2 2 64 2 minecraft:light_blue_concrete
# 四角贯通缺口。
fill 17 63 17 21 64 21 minecraft:air
fill -21 63 17 -17 64 21 minecraft:air
fill 17 63 -21 21 64 -17 minecraft:air
fill -21 63 -21 -17 64 -17 minecraft:air
# 四根内圈掩体柱。
fill 8 65 8 10 66 10 minecraft:deepslate_bricks
fill -10 65 8 -8 66 10 minecraft:deepslate_bricks
fill 8 65 -10 10 66 -8 minecraft:deepslate_bricks
fill -10 65 -10 -8 66 -8 minecraft:deepslate_bricks
return 1
