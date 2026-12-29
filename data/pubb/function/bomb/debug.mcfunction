# 诊断：/function pubb:bomb/debug —— 打印轰炸区当前状态
tellraw @s {"text":"[bomb] 状态 0空闲 / 1随机等待 / 2预告 / 3轰炸：","color":"gold"}
scoreboard players get #bomb_state safe_zone
tellraw @s {"text":"[bomb] 当前倒计时 #bomb_cd（tick）：","color":"gold"}
scoreboard players get #bomb_cd safe_zone
tellraw @s {"text":"[bomb] 本阶段窗口 #bomb_win（tick）：","color":"gold"}
scoreboard players get #bomb_win safe_zone
tellraw @s {"text":"[bomb] 目标点 x / z：","color":"gold"}
scoreboard players get #bomb_x safe_zone
scoreboard players get #bomb_z safe_zone
scoreboard players operation #dbg_wb safe_zone = #z_s zone_state
scoreboard players operation #dbg_wb safe_zone /= #c1000 zone_calc
tellraw @s {"text":"[bomb] 当前边界直径：","color":"gold"}
scoreboard players get #dbg_wb safe_zone
