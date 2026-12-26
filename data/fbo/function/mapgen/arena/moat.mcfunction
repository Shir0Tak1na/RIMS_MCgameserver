# FBO MapGen 模块 moat | 环形护城河（权重 30）：中央岛、外环与四座三格宽桥；无四角洞，外围出生点全在实心外环。
fill -24 63 -24 24 63 24 minecraft:dark_prismarine
fill -24 64 -24 24 64 24 minecraft:prismarine
# 中央岛顶面与中心标记。
fill -11 64 -11 11 64 11 minecraft:smooth_quartz
setblock 0 64 0 minecraft:sea_lantern
# 挖出宽 3 格的闭合护城河（y63..64 贯通），四条带互不重叠。
fill -14 63 -14 14 64 -12 minecraft:air
fill -14 63 12 14 64 14 minecraft:air
fill -14 63 -11 -12 64 11 minecraft:air
fill 12 63 -11 14 64 11 minecraft:air
# 东西南北四座桥：x/z -1..1 宽 3 格，跨过护城河；桥面中央用海晶灯标出。
fill -1 63 -14 1 64 -12 minecraft:polished_andesite
fill -1 63 12 1 64 14 minecraft:polished_andesite
fill -14 63 -1 -12 64 1 minecraft:polished_andesite
fill 12 63 -1 14 64 1 minecraft:polished_andesite
setblock 0 64 -13 minecraft:sea_lantern
setblock 0 64 13 minecraft:sea_lantern
setblock -13 64 0 minecraft:sea_lantern
setblock 13 64 0 minecraft:sea_lantern
# 中央岛四根两格高小柱：不挡桥口，也不占出生点。
fill 6 65 6 7 66 7 minecraft:deepslate_bricks
fill -7 65 6 -6 66 7 minecraft:deepslate_bricks
fill 6 65 -7 7 66 -6 minecraft:deepslate_bricks
fill -7 65 -7 -6 66 -6 minecraft:deepslate_bricks
return 1
