# 加权不放回：复制注册表到 queue，掷 1..总权重，由 pick_one 逐项扣减定位。
data modify storage fbo:mapgen queue set from storage fbo:mapgen modules
data remove storage fbo:mapgen sel
scoreboard players set #hit fbo_mapgen 0
scoreboard players set #mg_r fbo_mapgen 0
data modify storage fbo:mapgen rng.n set value 0
execute store result storage fbo:mapgen rng.n int 1 run scoreboard players get #mg_total fbo_mapgen
execute if score #mg_total fbo_mapgen matches 1.. run function fbo:mapgen/roll with storage fbo:mapgen rng
execute if score #mg_total fbo_mapgen matches 1.. run function fbo:mapgen/pick_one
