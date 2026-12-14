# 一次性建场：把主世界战场切成的 5 段结构模板平移到 bridge:arena
# 战场（新坐标）：x -18..18 / z -56..56 / y 64..111    备份：x -18..18 / z 200..312 / y 64..98
# 桥的 y 用实测值：主世界里红桥的红色混凝土落在 y 80..83（不是 64，放到 64 就贴在水面上了）
# 蓝方基地 2026-12-14 16:08 重存过（补上原先漏掉的一截），选框高度与红方不同：
# 落点 y=63 是实机目视校准的结果（蓝方比红方低 1 格起铺，才能在同一高度接上）。
# 两个基地的 x 起点各自差一格（主世界选框不是同一个起点）：红方 -18、蓝方 -17，
# 落点按实机目视校准，改这里就够，不用动得分判定盒。
# 基地仍是 y=64（地形底面），桥与基地各自用真实高度
# 沿 z 轴拼接（旧图 z -311..-199 整体 +255）：
#   红方基地 redbase 34 段 + 红桥 redbridge 20 + 中段 midconnector 5 + 蓝桥 bluebridge 20 + 蓝方基地 bluebase 34 = 113
# 建场开始就先作废旧备份：万一中途失败（区块没加载/模板缺失），#ready 不能停在 1，
# 否则下一局 start_build 会跳过重建、直接用空备份 restore，把场地整片抹成空气。
scoreboard players set #ready br_tmp 0
# 先强制加载（fill/clone/place 都走 getLoadedBlockPos，区块没加载会直接报 That position is not loaded）
function bridge:arena/forceload_on
execute in bridge:arena run fill -20 64 -58 20 120 58 minecraft:air
execute in bridge:arena run place template bridge:redbase -18 64 -56 none
execute in bridge:arena run place template bridge:redbridge 0 80 -22 none
execute in bridge:arena run place template bridge:midconnector 0 80 -2 none
execute in bridge:arena run place template bridge:bluebridge 0 80 3 none
execute in bridge:arena run place template bridge:bluebase -17 63 23 none
function bridge:arena/snapshot
scoreboard players set #ready br_tmp 1
tellraw @s {"text":"[战桥] 已按 5 段模板重建战场并建立备份（x -18..18 / z -56..56 → 备份 z 200..312）。","color":"green"}
