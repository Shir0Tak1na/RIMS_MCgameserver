# FBO 地图 1（fbo:mapgen）的 build 钩子：地图解析器已完成清场/区块预留后，调用随机模块生成器。
execute unless score #map fbo_tmp matches 1 run return 0
execute store result score #build_ok fbo_tmp run function fbo:mapgen/run
return run scoreboard players get #build_ok fbo_tmp
