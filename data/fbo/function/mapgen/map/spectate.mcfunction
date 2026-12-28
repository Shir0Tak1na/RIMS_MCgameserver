# FBO 地图 1（fbo:mapgen）的 spectate 钩子：从空中俯视竞技场；@s 为观战玩家，必须在 fbo:arena 调用。
execute unless score #map fbo_tmp matches 1 run return 0
tp @s 0.5 80 0.5 0 90
