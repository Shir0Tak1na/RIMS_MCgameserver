# @s = 一名被追踪的玩家：只清他自己的累计（中途补登记时用）
scoreboard players reset @s trace_hp
scoreboard players reset @s trace_ab
scoreboard players reset @s trace_pend
scoreboard players reset @s trace_pendab
scoreboard players reset @s trace_last
scoreboard players reset @s trace_out
scoreboard players reset @s trace_in
scoreboard players reset @s trace_hits
scoreboard players reset @s trace_opp
scoreboard players reset @s trace_oo
scoreboard players reset @s trace_oi
scoreboard players reset @s trace_oh
scoreboard players reset @s trace_att
scoreboard players reset @s trace_win
# 重置后立刻刷新血量/吸收快照，并清掉旧归因上下文。
function trace:flush
