# 列表展示函数：由 fbo:map/list 通过 #fbo:map/info 调用，@s 为执行查询的玩家。
# 不做 #map 守卫：必须让所有已注册地图都能在列表中介绍自己。
tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"地图 0  ","color":"yellow"},{"text":"classic49","color":"gold","bold":true},{"text":"（默认）— 49×49 悬浮擂台，4 个角缺口、4 根掩体柱，淘汰线 y≤56。","color":"gray"}]
