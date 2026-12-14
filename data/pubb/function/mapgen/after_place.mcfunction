# 放置成功后的统一收尾：地基 → 室内物资点 → pit 开挖标记
# 入参：storage pubb:mapgen job = {tpl,x,y,z,rot[,indoor][,pit]}
#       首次放置与重试放置走同一套逻辑，杜绝两边漂移
execute store result storage pubb:mapgen fill.x int 1 run data get storage pubb:mapgen job.x
execute store result storage pubb:mapgen fill.z int 1 run data get storage pubb:mapgen job.z
execute store result storage pubb:mapgen fill.base int 1 run data get storage pubb:mapgen job.y
execute store result score #fy mapgen run data get storage pubb:mapgen job.y
scoreboard players remove #fy mapgen 66
execute store result storage pubb:mapgen fill.h int 1 run scoreboard players get #fy mapgen
function pubb:mapgen/fill_module with storage pubb:mapgen fill
execute if data storage pubb:mapgen job.indoor run function pubb:mapgen/indoor_at_job with storage pubb:mapgen job
execute if data storage pubb:mapgen job.pit run function pubb:mapgen/pit_mark with storage pubb:mapgen job
