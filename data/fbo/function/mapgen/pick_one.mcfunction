# 读取队首权重；若随机数 r<=w 则命中并复制完整条目到 sel，否则 r-=w、丢弃队首继续。
execute store result score #w fbo_mapgen run data get storage fbo:mapgen queue[0].w
execute if score #mg_r fbo_mapgen <= #w fbo_mapgen run function fbo:mapgen/pick_hit
execute if score #hit fbo_mapgen matches 0 run scoreboard players operation #mg_r fbo_mapgen -= #w fbo_mapgen
execute if score #hit fbo_mapgen matches 0 run data remove storage fbo:mapgen queue[0]
execute if score #hit fbo_mapgen matches 0 if data storage fbo:mapgen queue[0] run function fbo:mapgen/pick_one
