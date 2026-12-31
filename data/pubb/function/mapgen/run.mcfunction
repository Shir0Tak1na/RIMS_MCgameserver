# 用 48x48 的岛屿模块随机铺满：5 x 5 = 25 格，覆盖 x -120..119 / z -120..119（共 240 格）
# 自带 mapgen 计分板，不依赖 zonez
# 清空区域时从 65 起，别把 64 的水面填掉： /fill -120 65 -120 119 319 119 air
scoreboard objectives add mapgen dummy "MapGen"
scoreboard players set #5 mapgen 5
scoreboard players set #48 mapgen 48
scoreboard players set #239 mapgen 120
# 放置偏移：按实测逐轴微调（正数往 +x/+z，负数往 -x/-z）
# 注意：每轮 run 都会把它们重置成这里的值，想长期生效就改这几行的初始值
scoreboard players set mg_dx mapgen 0
scoreboard players set mg_dz mapgen 0
# Y 轴偏移：正数整图抬高、负数压低；模块自身也可以带 dy（见 modules 头部说明）
scoreboard players set mg_dy mapgen 0
# 朝向：旋转暂未支持（室内点/挖洞坐标未做旋转变换）；step 会强制 mg_rot=0 并写入 rot=none
scoreboard players set mg_rot mapgen 0
scoreboard players set mg_i mapgen 0
scoreboard players set mg_ok mapgen 0
scoreboard players set mg_retry_ok mapgen 0
scoreboard players set mg_failed mapgen 0
scoreboard players set #mg_expect mapgen 25
scoreboard players set #map_failed rims_game 0
data modify storage pubb:mapgen retry set value []
execute if data storage pubb:mapgen job run data remove storage pubb:mapgen job

# 关键：先掐掉上一轮可能还在排队的放置链，否则两次 run 会叠在一起
schedule clear pubb:mapgen/step
schedule clear pubb:mapgen/retry
# 上一轮 carve 排的完成回调也要作废：令牌 +1 后，漏网的 done 会因令牌不符被丢弃
schedule clear pubb:mapgen/done
scoreboard players add mg_gen mapgen 1
# 手动重入 run 时先把就绪标记落下，避免开场保险拿旧标记提前入场
scoreboard players set #map_ready rims_game 0

# 清掉上一张图的室内物资点与残留标记（地面点由 loot/spawn 自己清）
execute in pubb:arena run forceload add -120 -120 119 119
execute in pubb:arena run kill @e[type=armor_stand,tag=loot_indoor]
execute in pubb:arena run kill @e[type=armor_stand,tag=endfield_pit]
execute in pubb:arena run kill @e[type=armor_stand,tag=mapgen_cursor]

# 读取模块注册表并汇总总权重（新增模块只需改 modules）
function pubb:mapgen/modules

# 强制加载 -120..119（16x16 = 256 区块，正好是上限）
execute in pubb:arena run forceload add -120 -120 119 119

function pubb:mapgen/step
