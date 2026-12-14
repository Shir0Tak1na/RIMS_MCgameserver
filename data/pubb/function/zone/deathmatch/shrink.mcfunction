# 60 秒压到 3x3；归零后标题确认
scoreboard players remove phasebare_time safe_zone 1
execute store result bossbar phase_bare value run scoreboard players get phasebare_time safe_zone
execute if score phasebare_time safe_zone matches 1.. run schedule function pubb:zone/deathmatch/shrink 1t
execute if score phasebare_time safe_zone matches 0 run title @a subtitle {"text":"DEATHMATCH","color":"red"}
execute if score phasebare_time safe_zone matches 0 run title @a title {"text":"3×3","color":"dark_red","bold":true}
