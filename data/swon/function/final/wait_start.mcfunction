# 最后一次转场结束：转场音乐到此为止
function rims:music/stop
scoreboard players set #state swon_state 3
scoreboard players set #timer swon_timer 3600
execute in swon:arena run worldborder center 119.5 119.5
execute in swon:arena run worldborder set 7 3600t
# 供仍存续的灾害（街机等）选取作用点：跟世界边界一起收，不再停在阶段 10 的 32
scoreboard players set #border_target swon_tmp 7
title @a title {"text":"FINAL ZONE","color":"dark_red","bold":true}
title @a subtitle {"text":"最终安全区将在 3 分钟内收缩 · 随后进入 DEATHMATCH","color":"red"}
