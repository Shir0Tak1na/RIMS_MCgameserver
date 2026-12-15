# @s = 本人：照当前装备/状态现算一份攻/防明细，再出自己的面板（/trigger trace_panel set 1）
function trace:zero
scoreboard players operation #pb trace_vals = @s trace_id
function trace:side_atk
function trace:side_def
scoreboard players operation #out trace_vals = @s trace_out
scoreboard players operation #out trace_vals *= #c10 trace_vals
scoreboard players operation #nin trace_vals = @s trace_in
scoreboard players operation #nin trace_vals *= #c10 trace_vals
scoreboard players operation #b2a trace_vals = @s trace_oo
scoreboard players operation #b2a trace_vals *= #c10 trace_vals
scoreboard players operation #a2b trace_vals = @s trace_oi
scoreboard players operation #a2b trace_vals *= #c10 trace_vals
scoreboard players operation #b2an trace_vals = @s trace_oh
scoreboard players operation #po trace_vals = @s trace_opp
scoreboard players operation #hitn trace_vals = @s trace_hits
data modify storage trace:data b set value {p:"me"}
function trace:build with storage trace:data b
execute store result storage trace:data me.po int 1 run scoreboard players get #po trace_vals
execute store result storage trace:data me.hitn int 1 run scoreboard players get #hitn trace_vals
function trace:panel with storage trace:data me
