# 地图接口（classic49，ID 0）：按 fbo_slot 把 @s（fbo_alive）送到默认擂台的八个出生点。
# 调用上下文：已在 fbo:arena，@s 为单个参赛者。发车与 to_top 复活都会调用这里。
execute unless score #map fbo_tmp matches 0 run return 0
execute if score @s fbo_slot matches 1 run tp @s 0.5 65 -20.5 0 0
execute if score @s fbo_slot matches 2 run tp @s 15.5 65 -14.5 45 0
execute if score @s fbo_slot matches 3 run tp @s 21.5 65 0.5 90 0
execute if score @s fbo_slot matches 4 run tp @s 15.5 65 15.5 135 0
execute if score @s fbo_slot matches 5 run tp @s 0.5 65 21.5 180 0
execute if score @s fbo_slot matches 6 run tp @s -14.5 65 15.5 -135 0
execute if score @s fbo_slot matches 7 run tp @s -20.5 65 0.5 -90 0
execute if score @s fbo_slot matches 8 run tp @s -14.5 65 -14.5 -45 0
