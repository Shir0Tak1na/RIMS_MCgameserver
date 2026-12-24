# FBO 地图 1（fbo:mapgen）的 spawn 钩子：8 个坐标均位于三种模块共用的实心外环/台面 (y64) 上方一格。
# 与 classic49 完全一致；@s 为待传送玩家，必须在 fbo:arena 调用。
execute unless score #map fbo_tmp matches 1 run return 0
tp @s 0.5 65 -20.5 0 0
tp @s 15.5 65 -14.5 45 0
tp @s 21.5 65 0.5 90 0
tp @s 15.5 65 15.5 135 0
tp @s 0.5 65 21.5 180 0
tp @s -14.5 65 15.5 -135 0
tp @s -20.5 65 0.5 -90 0
tp @s -14.5 65 -14.5 -45 0
