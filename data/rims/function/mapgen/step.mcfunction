# 放置第 mg_i 格（0..24）：格心 = -239 + (i % 5) * 48，-239 + (i / 5) * 48
# 模块的 tpl / y / 室内 / pit 全部来自 rims:mapgen/modules，本函数不含任何模块硬编码
scoreboard players operation mg_x mapgen = mg_i mapgen
scoreboard players operation mg_x mapgen %= #5 mapgen
scoreboard players operation mg_x mapgen *= #48 mapgen
scoreboard players operation mg_x mapgen -= #239 mapgen
scoreboard players operation mg_z mapgen = mg_i mapgen
scoreboard players operation mg_z mapgen /= #5 mapgen
scoreboard players operation mg_z mapgen *= #48 mapgen
scoreboard players operation mg_z mapgen -= #239 mapgen
scoreboard players operation mg_sx mapgen = mg_x mapgen
scoreboard players operation mg_sx mapgen += mg_dx mapgen
scoreboard players operation mg_sz mapgen = mg_z mapgen
scoreboard players operation mg_sz mapgen += mg_dz mapgen

# 按权重抽取模块（写 storage rims:mapgen sel）
function rims:mapgen/pick

# 组装任务 job = {tpl,x,y,z,rot[,indoor][,pit]}
data modify storage rims:mapgen job set value {}
execute store result storage rims:mapgen job.x int 1 run scoreboard players get mg_sx mapgen
execute store result storage rims:mapgen job.z int 1 run scoreboard players get mg_sz mapgen
execute store result storage rims:mapgen job.y int 1 run data get storage rims:mapgen sel.y
data modify storage rims:mapgen job.tpl set from storage rims:mapgen sel.tpl
execute if data storage rims:mapgen sel.indoor run data modify storage rims:mapgen job.indoor set from storage rims:mapgen sel.indoor
execute if data storage rims:mapgen sel.pit run data modify storage rims:mapgen job.pit set from storage rims:mapgen sel.pit

# 朝向：mg_rot=0 不旋转；=1 随机 0/90/180/270
execute store result score mg_r mapgen run random value 1..4
execute if score mg_rot mapgen matches 0 run data modify storage rims:mapgen job.rot set value "none"
execute if score mg_rot mapgen matches 1 if score mg_r mapgen matches 1 run data modify storage rims:mapgen job.rot set value "none"
execute if score mg_rot mapgen matches 1 if score mg_r mapgen matches 2 run data modify storage rims:mapgen job.rot set value "clockwise_90"
execute if score mg_rot mapgen matches 1 if score mg_r mapgen matches 3 run data modify storage rims:mapgen job.rot set value "180"
execute if score mg_rot mapgen matches 1 if score mg_r mapgen matches 4 run data modify storage rims:mapgen job.rot set value "anticlockwise_90"
execute unless data storage rims:mapgen job.rot run data modify storage rims:mapgen job.rot set value "none"

# 放置：成功 → 通用收尾；失败 → 入重试队列（连同 indoor/pit 一起，重试后才不会丢点位）
function rims:mapgen/place with storage rims:mapgen job
scoreboard players operation mg_ok mapgen += mg_tmp mapgen
execute if score mg_tmp mapgen matches 0 run data modify storage rims:mapgen retry append from storage rims:mapgen job
execute if score mg_tmp mapgen matches 1 run function rims:mapgen/after_place

scoreboard players add mg_i mapgen 1
execute if score mg_i mapgen matches ..24 run schedule function rims:mapgen/step 12t
execute if score mg_i mapgen matches 25 run function rims:mapgen/retry
