# DEATHMATCH：边界 7 → 3（60 秒），圈心 3×3 持续空投威胁（沿用 PUBB 的终局空投思路）
scoreboard players set #state swon_state 4
scoreboard players set #timer swon_timer 1200
execute in swon:arena run worldborder center 119.5 119.5
execute in swon:arena run worldborder set 3 1200t
scoreboard players set #border_target swon_tmp 3
title @a title {"text":"DEATHMATCH","color":"red","bold":true}
title @a subtitle {"text":"安全区将在 60 秒内压缩到 3×3","color":"dark_red"}
function swon:final/threat_start
