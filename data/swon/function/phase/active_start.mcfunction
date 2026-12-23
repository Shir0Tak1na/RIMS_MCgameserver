# 转场结束：转场音乐到此为止
function rims:music/stop
scoreboard players set #state swon_state 2
scoreboard players set #phase_tick swon_tmp 0
scoreboard players operation #timer swon_timer = cfg_stage swon_cfg
scoreboard players operation #timer swon_timer *= #20 swon_tmp
function swon:disaster/phase/start
title @a subtitle {"text":"灾害时段开始","color":"red"}
