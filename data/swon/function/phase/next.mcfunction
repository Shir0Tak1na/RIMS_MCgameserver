scoreboard players add #phase swon_phase 1
scoreboard players set #state swon_state 1
# 阶段间转场：cfg_transition 秒 → tick
scoreboard players operation #timer swon_timer = cfg_transition swon_cfg
scoreboard players operation #timer swon_timer *= #20 swon_tmp
scoreboard players set #prepare_wait swon_tmp 0
scoreboard players operation #border_elapsed swon_tmp = #phase swon_phase
scoreboard players remove #border_elapsed swon_tmp 1
scoreboard players operation #border_elapsed swon_tmp *= #23 swon_tmp
scoreboard players operation #border_target swon_tmp = #239 swon_tmp
scoreboard players operation #border_target swon_tmp -= #border_elapsed swon_tmp
execute store result storage swon:runtime border.size int 1 run scoreboard players get #border_target swon_tmp
execute store result storage swon:runtime border.ticks int 1 run scoreboard players get #timer swon_timer
function swon:phase/border_transition with storage swon:runtime border
title @a subtitle [{"text":"阶段结算中 · "},{"score":{"name":"cfg_transition","objective":"swon_cfg"}},{"text":" 秒后进入下一阶段","color":"yellow"}]
function swon:disaster/phase/prepare
# cue 3：转场时间
function rims:music/swon_transition
