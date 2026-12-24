# 以掉出擂台的玩家为 @s：移出存活名单、转旁观，再由地图的 spectate 钩子安排观战点，不触发死亡界面。
tag @s remove fbo_alive
tag @s add fbo_out
gamemode spectator @s
clear @s
effect clear @s
# 地图接口：淘汰后把 @s（旁观模式）送到该地图的观战位置。
execute in fbo:arena run function #fbo:map/spectate
title @s title {"text":"OUT","color":"red","bold":true}
title @s subtitle {"text":"你被击落了，等待本局结束。","color":"gray"}
function fbo:event/on_eliminate
