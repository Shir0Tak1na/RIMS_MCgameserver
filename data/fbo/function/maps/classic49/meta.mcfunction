# 地图接口（classic49，ID 0，默认参考地图）：登记存活资格并设置淘汰线。
# 只有 #map 快照为 0 时本函数才生效；必须设置 #map_ok=1，#fall_y 是对应的淘汰 Y。
execute unless score #map fbo_tmp matches 0 run return 0
scoreboard players set #map_ok fbo_tmp 1
scoreboard players set #fall_y fbo_tmp 56
