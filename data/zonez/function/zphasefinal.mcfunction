scoreboard players set #hud_src rims_game 7
# 终局阶段：phase_bare 进度条从 1200 走到 0，和 worldborder set 7 1200t（60 秒）的收缩同步
# 归零后进入 3 分钟 DEATHMATCH 倒计时（3600t）
# 由 zonez:zphaseend schedule 进来；zreset 会 clear 掉这条链
scoreboard players remove phasebare_time safe_zone 1
execute store result bossbar phase_bare value run scoreboard players get phasebare_time safe_zone

execute if score phasebare_time safe_zone matches 1.. run schedule function zonez:zphasefinal 1t

execute if score phasebare_time safe_zone matches 0 run title @a subtitle {"text":"最终安全区已锁定 7x7","color":"red"}
execute if score phasebare_time safe_zone matches 0 run title @a title {"text":"FINAL ZONE","color":"dark_red","bold":true}
execute if score phasebare_time safe_zone matches 0 run function zonez:zdeathmatch_wait_start
