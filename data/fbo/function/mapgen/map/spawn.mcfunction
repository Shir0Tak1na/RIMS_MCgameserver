# FBO 地图 1（fbo:mapgen）的 spawn 钩子：按当前 fbo_slot（1..8）把玩家送到对应出生点。
# 8 个坐标均位于三种模块共用的实心外环/台面 (y64) 上方一格，与 classic49 一致。
# 发车用本局固定槽位；to_top 掉台复活时核心会临时给随机槽位，传送后再恢复固定槽位。
# 两种调用都必须只执行当前槽位对应的一条 tp，不能依次执行全部 tp。
execute unless score #map fbo_tmp matches 1 run return 0
execute if score @s fbo_slot matches 1 run tp @s 0.5 65 -20.5 0 0
execute if score @s fbo_slot matches 2 run tp @s 15.5 65 -14.5 45 0
execute if score @s fbo_slot matches 3 run tp @s 21.5 65 0.5 90 0
execute if score @s fbo_slot matches 4 run tp @s 15.5 65 15.5 135 0
execute if score @s fbo_slot matches 5 run tp @s 0.5 65 21.5 180 0
execute if score @s fbo_slot matches 6 run tp @s -14.5 65 15.5 -135 0
execute if score @s fbo_slot matches 7 run tp @s -20.5 65 0.5 -90 0
execute if score @s fbo_slot matches 8 run tp @s -14.5 65 -14.5 -45 0
