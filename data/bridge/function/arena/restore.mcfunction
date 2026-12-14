execute unless score #ready br_tmp matches 1 run return 0
# 备份在独立区域（x -18..18 / z 200..312），不再有上下叠放，无需缓冲层
execute in bridge:arena run clone -18 64 200 18 98 312 -18 64 -56 replace
# 备份只盖到 y 98，玩家在顶上（y >= 99）堆的方块不会被 clone 回来，必须显式清成空气
# 每层 37×113 = 4181 格，fill 单条上限 32768 格 → 一次最多 7 层；这里清 y 99..119（21 层，拆 3 条）
# 想清更高就照这个 7 层一段继续往下加（每 +1 段 = +7 格高度）
execute in bridge:arena run fill -18 99 -56 18 105 56 air
execute in bridge:arena run fill -18 106 -56 18 112 56 air
execute in bridge:arena run fill -18 113 -56 18 119 56 air
# 清理盒要盖满战场 x -18..18：起点 -18 + dx=36 正好到 18
# 纵向跟着清到 y 119（y=63 起，dy=56 → 63..119）：站在顶上塔上的人、射上去的箭、掉落物一起收掉
execute in bridge:arena run kill @e[type=!player,x=-18,y=63,z=-58,dx=36,dy=56,dz=117]
