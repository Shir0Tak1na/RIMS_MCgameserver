# 无颜色版本（手动调用时经 rims:ui 申请显示，可由 pubb:hud/release、pubb:game/stop 或 /reload 释放）
scoreboard objectives remove rims_hud
scoreboard objectives add rims_hud dummy "R.I.M.S."
scoreboard players set 阶段 rims_hud 0
scoreboard players set 剩余 rims_hud 0
scoreboard players set 存活 rims_hud 0
scoreboard players set 边界 rims_hud 0
function pubb:hud/acquire
