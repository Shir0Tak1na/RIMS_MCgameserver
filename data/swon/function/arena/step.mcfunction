# 放置第 mg_i 格（0..24）：格原点 = (i%5)*48, (i/5)*48 —— 覆盖 x/z 0..239
scoreboard players operation mg_x swon_map = mg_i swon_map
scoreboard players operation mg_x swon_map %= #5 swon_map
scoreboard players operation mg_x swon_map *= #48 swon_map
scoreboard players operation mg_z swon_map = mg_i swon_map
scoreboard players operation mg_z swon_map /= #5 swon_map
scoreboard players operation mg_z swon_map *= #48 swon_map
function swon:arena/pick
data modify storage swon:arena job set value {}
execute store result storage swon:arena job.x int 1 run scoreboard players get mg_x swon_map
execute store result storage swon:arena job.z int 1 run scoreboard players get mg_z swon_map
# job.y = 模块 y + 可选 dy（与 pubb:mapgen/step 同一套；没有 dy 时行为不变）
scoreboard players set #job_y swon_map 0
execute store result score #job_y swon_map run data get storage swon:arena sel.y
scoreboard players set #dy swon_map 0
execute if data storage swon:arena sel.dy run execute store result score #dy swon_map run data get storage swon:arena sel.dy
scoreboard players operation #job_y swon_map += #dy swon_map
execute store result storage swon:arena job.y int 1 run scoreboard players get #job_y swon_map
data modify storage swon:arena job.tpl set from storage swon:arena sel.tpl
data modify storage swon:arena job.rot set value "none"
function swon:arena/place with storage swon:arena job
execute if score mg_tmp swon_map matches 1 run function swon:arena/after_place
scoreboard players add mg_i swon_map 1
execute if score mg_i swon_map matches ..24 run schedule function swon:arena/step 12t
# 25 列放完后先补齐地下基层，再由 fill_under4 调用 done 标记地图就绪
# 25 格全部成功才继续回填；有模块没放上就报失败，别把缺块的图当就绪图
# （下一步由 fill_under4 调 done；失败走 fail，plan 的备场超时会收掉这次开局）
execute if score mg_i swon_map matches 25 if score mg_ok swon_map matches 25 run function swon:arena/fill_under
execute if score mg_i swon_map matches 25 unless score mg_ok swon_map matches 25 run function swon:arena/fail
