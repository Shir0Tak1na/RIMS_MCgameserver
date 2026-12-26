# FBO MapGen 模块 ziggurat | 阶梯神庙（权重 30）：49×49 砂岩台 + 四角贯通缺口 + 中央三级阶梯金字塔。
# 金字塔最高层在 y67，站在任何出生点 y65 都不会被围住；可逐级跳上顶部争夺视野。
fill -24 63 -24 24 63 24 minecraft:sandstone
fill -24 64 -24 24 64 24 minecraft:smooth_sandstone
fill -21 64 -21 21 64 21 minecraft:cut_sandstone
# 四角贯通缺口。
fill 17 63 17 21 64 21 minecraft:air
fill -21 63 17 -17 64 21 minecraft:air
fill 17 63 -21 21 64 -17 minecraft:air
fill -21 63 -21 -17 64 -17 minecraft:air
# 中央三级金字塔：15×15、9×9、3×3；顶层铺海晶灯。
fill -7 65 -7 7 65 7 minecraft:red_sandstone
fill -4 66 -4 4 66 4 minecraft:chiseled_red_sandstone
fill -1 67 -1 1 67 1 minecraft:sea_lantern
return 1
