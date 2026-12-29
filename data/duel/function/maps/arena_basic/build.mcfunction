# Map 1：建造 33×33 封闭单挑竞技场（底层基岩防 BuildUHC 挖穿，顶部空气屏障防翻墙）
execute unless score #map duel_tmp matches 1 run return 0
# 基岩底板 + 平滑石英/安山岩地面
fill -16 63 -16 16 63 16 minecraft:bedrock
fill -16 64 -16 16 64 16 minecraft:polished_andesite
fill -14 64 -14 14 64 14 minecraft:smooth_quartz
fill -16 64 0 16 64 0 minecraft:light_gray_concrete
# 四周 8 格高围墙（基岩外框 + 石砖内壁 + 屏障防翻越）
fill -17 63 -17 17 72 -17 minecraft:stone_bricks
fill -17 63 17 17 72 17 minecraft:stone_bricks
fill -17 63 -16 -17 72 16 minecraft:stone_bricks
fill 17 63 -16 17 72 16 minecraft:stone_bricks
fill -17 73 -17 17 82 -17 minecraft:barrier
fill -17 73 17 17 82 17 minecraft:barrier
fill -17 73 -16 -17 82 16 minecraft:barrier
fill 17 73 -16 17 82 16 minecraft:barrier
# 顶部空气屏障封顶，防止 BuildUHC/Crossbow 翻墙越界
fill -16 82 -16 16 82 16 minecraft:barrier
# 出生点标记
setblock 0 64 -13 minecraft:light_blue_concrete
setblock 0 64 13 minecraft:red_concrete
execute unless block 0 64 -13 minecraft:light_blue_concrete run return 0
execute unless block 0 64 13 minecraft:red_concrete run return 0
scoreboard players set #build_ok duel_tmp 1
return 1
