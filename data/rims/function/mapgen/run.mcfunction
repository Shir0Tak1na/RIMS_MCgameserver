# 用 48x48 的岛屿模块随机铺满：5 x 5 = 25 格，覆盖 x -239..0 / z -239..0（共 240 格）
# 自带 mapgen 计分板，不依赖 zonez
# 清空区域时从 65 起，别把 64 的基岩填掉： /fill -239 65 -239 0 319 0 air
scoreboard objectives add mapgen dummy "MapGen"
scoreboard players set #5 mapgen 5
scoreboard players set #48 mapgen 48
scoreboard players set #239 mapgen 239
# 放置偏移：按实测逐轴微调（正数往 +x/+z，负数往 -x/-z）
scoreboard players set mg_dx mapgen 0
scoreboard players set mg_dz mapgen 0
# 朝向：0 = 不旋转（先保证对齐）；1 = 随机旋转（会绕原点转，暂不推荐）
scoreboard players set mg_rot mapgen 0
scoreboard players set mg_i mapgen 0
scoreboard players set mg_ok mapgen 0
scoreboard players set mg_retry_ok mapgen 0
scoreboard players set mg_failed mapgen 0
scoreboard players set #mg_expect mapgen 25
scoreboard players set #map_failed rims_game 0
data modify storage rims:mapgen retry set value []
execute if data storage rims:mapgen job run data remove storage rims:mapgen job

# 关键：先掐掉上一轮可能还在排队的放置链，否则两次 run 会叠在一起
schedule clear rims:mapgen/step
schedule clear rims:mapgen/retry

# 清掉上一张图的室内物资点与残留标记（地面点由 loot/spawn 自己清）
forceload add -239 -239 0 0
kill @e[type=armor_stand,tag=loot_indoor]
kill @e[type=armor_stand,tag=endfield_pit]
kill @e[type=armor_stand,tag=mapgen_cursor]

# 读取模块注册表并汇总总权重（新增模块只需改 modules）
function rims:mapgen/modules

# 强制加载 -239..0（16x16 = 256 区块，正好是上限）
forceload add -239 -239 0 0

function rims:mapgen/step
