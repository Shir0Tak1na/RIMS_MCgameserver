# 主持人视角的状态摘要： /function pubb:game/status
tellraw @s {"text":"──── R.I.M.S. 对局状态 ────","color":"#95ffe9","bold":true}
tellraw @s {"text":"状态机：","color":"gray","extra":[{"score":{"name":"state","objective":"rims_game"}},{"text":"（0空闲 1清场 2建图 3空投 4对局 5终局 6结算 7死斗）"}]}
tellraw @s {"text":"地图就绪：","color":"gray","extra":[{"score":{"name":"#map_ready","objective":"rims_game"}},{"text":"   建图进度：","color":"gray"},{"score":{"name":"mg_i","objective":"mapgen"}},{"text":" / 25   失败标记：","color":"gray"},{"score":{"name":"#map_failed","objective":"rims_game"}},{"text":"   失败模块：","color":"gray"},{"score":{"name":"mg_failed","objective":"mapgen"}}]}
tellraw @s {"text":"空投：active=","color":"gray","extra":[{"score":{"name":"drop_active","objective":"rims_drop"}},{"text":"  wait=","color":"gray"},{"score":{"name":"drop_wait","objective":"rims_drop"}},{"text":"  timer=","color":"gray"},{"score":{"name":"drop_timer","objective":"rims_drop"}}]}
tellraw @s {"text":"开场等待：","color":"gray","extra":[{"score":{"name":"lobby_time","objective":"rims_game"}},{"text":"   存活：","color":"gray"},{"score":{"name":"alive","objective":"rims_game"}}]}
function pubb:signup/limits
function rims:signup/status
function rims:plan/status
