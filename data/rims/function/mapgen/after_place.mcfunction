# 放置成功后的统一收尾：地基 → 室内物资点 → pit 开挖标记
# 入参：storage rims:mapgen job = {tpl,x,y,z,rot[,indoor][,pit]}
#       首次放置与重试放置走同一套逻辑，杜绝两边漂移
execute store result storage rims:mapgen fill.x int 1 run data get storage rims:mapgen job.x
execute store result storage rims:mapgen fill.z int 1 run data get storage rims:mapgen job.z
execute store result storage rims:mapgen fill.base int 1 run data get storage rims:mapgen job.y
execute store result score #fy mapgen run data get storage rims:mapgen job.y
scoreboard players remove #fy mapgen 66
execute store result storage rims:mapgen fill.h int 1 run scoreboard players get #fy mapgen
function rims:mapgen/fill_module with storage rims:mapgen fill
execute if data storage rims:mapgen job.indoor run function rims:mapgen/indoor_at_job with storage rims:mapgen job
execute if data storage rims:mapgen job.pit run function rims:mapgen/pit_mark with storage rims:mapgen job
