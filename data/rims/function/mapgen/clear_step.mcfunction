# 分段清空：按 16x16x255 的区块柱扫，每 tick 只清一根柱子
# 240x240 → 15x15 = 225 根；一根约 6.5 万格、只碰 4 个区块
# （原来每 tick 一整层 fill 会同时动 225 个区块，区块/光照更新量是现在的 50 倍，所以卡）
# 单 tick 峰值与一次 place template 同量级；总时长 225 tick ≈ 11.25 秒
scoreboard players operation mg_cx mapgen = mg_c mapgen
scoreboard players operation mg_cx mapgen %= #15 mapgen
scoreboard players operation mg_cx mapgen *= #16 mapgen
scoreboard players operation mg_cx mapgen += #m239 mapgen
scoreboard players operation mg_cz mapgen = mg_c mapgen
scoreboard players operation mg_cz mapgen /= #15 mapgen
scoreboard players operation mg_cz mapgen *= #16 mapgen
scoreboard players operation mg_cz mapgen += #m239 mapgen
scoreboard players operation mg_ex mapgen = mg_cx mapgen
scoreboard players add mg_ex mapgen 15
scoreboard players operation mg_ez mapgen = mg_cz mapgen
scoreboard players add mg_ez mapgen 15
execute store result storage rims:mapgen c.x1 int 1 run scoreboard players get mg_cx mapgen
execute store result storage rims:mapgen c.z1 int 1 run scoreboard players get mg_cz mapgen
execute store result storage rims:mapgen c.x2 int 1 run scoreboard players get mg_ex mapgen
execute store result storage rims:mapgen c.z2 int 1 run scoreboard players get mg_ez mapgen
function rims:mapgen/clear with storage rims:mapgen c

scoreboard players add mg_c mapgen 1
execute if score mg_c mapgen matches ..224 run schedule function rims:mapgen/clear_step 1t
execute if score mg_c mapgen matches 225.. run function rims:mapgen/run
