# 地面物资刷新：锚点（地图中心）撒点 → 逐点沉到自然地表 → 垂直复核 → 放箱子
# 撒点为什么不用 spreadplayers：26.3 的 spreadplayers 用 Position.isSafe() 把关，
#   落点必须「脚下不是流体」且在 #minecraft:entities_can_teleport_to（= #minecraft:blocks_motion）里；
#   水面、花草、雪层、藤蔓、睡莲这些非完整方块都会被反复重抽掉，物资永远刷不上去。
#   现在改成自己掷随机坐标（圆内拒绝采样）+ 从 y=320 往下沉到「脚下不是空气」的那一格。
# 想要更多/更少物资，改 cfg_loot 即可（每 tick 落一个点，100 个约 5~7 秒）

# 先把上一轮可能还在排队的链停掉，避免重复撒点、或旧复核提前放箱
schedule clear pubb:loot/summon_point
schedule clear pubb:loot/scan_tick
schedule clear pubb:loot/place_all
schedule clear pubb:loot/ensure
schedule clear pubb:loot/settle
schedule clear pubb:loot/glow_end

# sink 的深度分要用 loot_scan；scan_start 也会 add 一次（重复 add 只报 already exists，无害）
scoreboard objectives add loot_scan dummy "Loot Scan"

# 只清「地面随机点」：室内固定点（loot_indoor）是建图时埋好的，必须留着
execute as @e[type=armor_stand,tag=loot_point,tag=!loot_indoor] at @s if block ~ ~ ~ #minecraft:shulker_boxes run setblock ~ ~ ~ air
execute as @e[type=armor_stand,tag=loot_point,tag=!loot_indoor] at @s if block ~ ~ ~ minecraft:barrel run setblock ~ ~ ~ air
execute in pubb:arena run kill @e[type=armor_stand,tag=loot_point,tag=!loot_indoor]
execute in pubb:arena run kill @e[type=armor_stand,tag=loot_new]
execute in pubb:arena run kill @e[tag=lootglow]
execute in pubb:arena run forceload add -120 -120 119 119

# 统一光色：不再按品质分色，避免跳伞时一眼看出哪个是 rich
team add loot_all
team modify loot_all color white

scoreboard players set #glow_on rims_game 0
# 撒点锚点 = 地图中心 (-1,-1)，半径 116 → 落点 x/z ∈ -117..115，正好铺满 -120..119 的地图。
# 不能拿 zsetup 的圈心当锚点：它是 -180..-60 随机的，半径 116 会撒到图外的野地上。
scoreboard players set #ax rims_game -1
scoreboard players set #az rims_game -1
scoreboard players set #r2 rims_game 13456
# 地面随机点数量 = cfg_loot（室内固定物资点单独计算，不占用这个总数）
scoreboard players operation loot_n safe_zone = cfg_loot rims_cfg
function pubb:loot/summon_point
