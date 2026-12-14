# 3 分钟等待；归零后进入 DEATHMATCH
scoreboard players remove phasebare_time safe_zone 1
execute store result bossbar phase_bare value run scoreboard players get phasebare_time safe_zone
execute if score phasebare_time safe_zone matches 600 run title @a actionbar {"text":"1 分钟后 DEATHMATCH","color":"red"}
execute if score phasebare_time safe_zone matches 200 run title @a actionbar {"text":"10 秒后 DEATHMATCH","color":"dark_red"}
execute if score phasebare_time safe_zone matches 1.. run schedule function pubb:zone/deathmatch/wait 1t
execute if score phasebare_time safe_zone matches 0 run function pubb:zone/deathmatch
