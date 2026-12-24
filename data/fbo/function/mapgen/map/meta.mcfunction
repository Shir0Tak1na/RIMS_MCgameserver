# FBO 地图 1（fbo:mapgen）的 meta 钩子：无执行实体要求，只写配置/状态分数。
# 本图也采用 y>56 的淘汰线；build 钩子每次运行才随机抽模块，不固定某一张图。
execute unless score #map fbo_tmp matches 1 run return 0
scoreboard players set #map_ok fbo_tmp 1
scoreboard players set #fall_y fbo_tmp 56
