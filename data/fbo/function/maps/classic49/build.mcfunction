# 地图接口（classic49，ID 0）：默认 49×49 悬浮擂台。由 #fbo:map/build 在 fbo:arena 内调用。
execute unless score #map fbo_tmp matches 0 run return 0
# 清理自己的施工区 y=56..90、x/z=-27..27，保证重复调用幂等；不会碰到管理区外的方块。
# 55×55×10=30250、55×55×5=15125，均低于原版 max_block_modifications 默认上限 32768；分 4 段。
fill -27 56 -27 27 65 27 minecraft:air
fill -27 66 -27 27 75 27 minecraft:air
fill -27 76 -27 27 85 27 minecraft:air
fill -27 86 -27 27 90 27 minecraft:air
# 49×49 主台：底层深板岩瓦、外层磨制安山岩、内层平滑石英、中心浅蓝混凝土标点。
fill -24 63 -24 24 63 24 minecraft:deepslate_tiles
fill -24 64 -24 24 64 24 minecraft:polished_andesite
fill -21 64 -21 21 64 21 minecraft:smooth_quartz
fill -2 64 -2 2 64 2 minecraft:light_blue_concrete
# 四角各留一个 5×5 贯通缺口：可以直接击落，也可以用羊毛搭桥/封口；不压住任何一个出生点。
fill 17 63 17 21 64 21 minecraft:air
fill -21 63 17 -17 64 21 minecraft:air
fill 17 63 -21 21 64 -17 minecraft:air
fill -21 63 -21 -17 64 -17 minecraft:air
# 四个内圈 3×3×2 深板岩砖掩体柱：挡住平射箭线并制造近战绕柱，顶部可垫羊毛上去捡箭。
fill 8 65 8 10 66 10 minecraft:deepslate_bricks
fill -10 65 8 -8 66 10 minecraft:deepslate_bricks
fill 8 65 -10 10 66 -8 minecraft:deepslate_bricks
fill -10 65 -10 -8 66 -8 minecraft:deepslate_bricks
scoreboard players set #build_ok fbo_tmp 1
return 1
