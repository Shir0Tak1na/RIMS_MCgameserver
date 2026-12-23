# DEATHMATCH 计时：60 秒压到 3×3 后锁定；胜负由 game/check_alive 判定
execute unless score #state swon_state matches 4 run return 0
scoreboard players remove #timer swon_timer 1
execute if score #timer swon_timer matches 600 run title @a actionbar {"text":"30 秒后缩到 3×3","color":"red"}
execute if score #timer swon_timer matches ..0 run function swon:final/zone_lock
