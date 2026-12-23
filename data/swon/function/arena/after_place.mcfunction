# 放置成功后的收尾：地基填充（与 PUBB 的 fill_module 同一套算法）
execute store result storage swon:arena fill.x int 1 run data get storage swon:arena job.x
execute store result storage swon:arena fill.z int 1 run data get storage swon:arena job.z
execute store result storage swon:arena fill.base int 1 run data get storage swon:arena job.y
execute store result score #fy swon_map run data get storage swon:arena job.y
scoreboard players remove #fy swon_map 66
execute store result storage swon:arena fill.h int 1 run scoreboard players get #fy swon_map
function swon:arena/fill_module with storage swon:arena fill
scoreboard players add mg_ok swon_map 1
