# 将注册表复制到临时队列 sumq，并清零总权重/模块数；sum_one 递归读取后移除队首。
scoreboard players set #mg_total fbo_mapgen 0
scoreboard players set #mg_count fbo_mapgen 0
data modify storage fbo:mapgen sumq set from storage fbo:mapgen modules
execute if data storage fbo:mapgen sumq[0] run function fbo:mapgen/sum_one
