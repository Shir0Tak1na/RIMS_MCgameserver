# 以 @s? 否：本函数只用全局假名分数，不需要执行实体。
execute store result score #w fbo_mapgen run data get storage fbo:mapgen sumq[0].w
execute if score #w fbo_mapgen matches 1.. run scoreboard players operation #mg_total fbo_mapgen += #w fbo_mapgen
execute if score #w fbo_mapgen matches 1.. run scoreboard players add #mg_count fbo_mapgen 1
data remove storage fbo:mapgen sumq[0]
execute if data storage fbo:mapgen sumq[0] run function fbo:mapgen/sum_one
