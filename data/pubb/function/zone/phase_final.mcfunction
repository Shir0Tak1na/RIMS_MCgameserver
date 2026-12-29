scoreboard players set #hud_src rims_game 7
# 第五次普通缩圈（→11×11）：phase_bare 进度条与 cfg_s4 时长的权威线性缩圈同步
# 归零后进入 180 秒 DEATHMATCH 等待，期间档位已是2.5
# 由 pubb:zone/phase_end schedule 进来；zreset 会 clear 掉这条链
scoreboard players remove phasebare_time safe_zone 1
execute store result bossbar phase_bare value run scoreboard players get phasebare_time safe_zone

execute if score phasebare_time safe_zone matches 1.. run schedule function pubb:zone/phase_final 1t

execute if score phasebare_time safe_zone matches 0 run title @a subtitle {"text":"最终安全区已锁定 11x11","color":"red"}
execute if score phasebare_time safe_zone matches 0 run title @a title {"text":"FINAL ZONE","color":"dark_red","bold":true}
execute if score phasebare_time safe_zone matches 0 run function pubb:zone/deathmatch/wait_start
