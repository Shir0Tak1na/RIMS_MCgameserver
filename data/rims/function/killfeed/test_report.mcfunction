# 手动触发一次死亡播报（用来单独验证播报链路）
tellraw @s {"text":"[kf] 手动触发死亡播报…","color":"gold"}
function rims:killfeed/report
