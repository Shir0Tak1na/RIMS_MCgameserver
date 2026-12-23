execute unless score #state swon_state matches 3 run return 0
scoreboard players remove #timer swon_timer 1
execute if score #timer swon_timer matches 600 run title @a actionbar {"text":"1 分钟后 DEATHMATCH","color":"red"}
execute if score #timer swon_timer matches 200 run title @a actionbar {"text":"10 秒后 DEATHMATCH","color":"dark_red"}
execute if score #timer swon_timer matches ..0 run function swon:final/start
