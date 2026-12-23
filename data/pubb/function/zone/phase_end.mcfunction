scoreboard players set #hud_src rims_game 7
#终局之战的显示面板。
bossbar set phase_bar0 visible false
bossbar set phase_bar1 visible false
bossbar set phase_bar2 visible false
bossbar set phase_bar3 visible false
bossbar set phase_bar4 visible false
bossbar set phase_bare visible true
bossbar set phase_bare style progress
scoreboard players operation #ft rims_cfg = cfg_s4 rims_cfg
scoreboard players operation #ft rims_cfg *= #20 rims_cfg
execute store result bossbar phase_bare max run scoreboard players get #ft rims_cfg
bossbar set phase_bare color red
bossbar set phase_bare players @a
scoreboard players operation phasebare_time safe_zone = #ft rims_cfg
execute store result bossbar phase_bare value run scoreboard players get phasebare_time safe_zone
# 和 worldborder set 7 1200t 同步的 60 秒倒计时，由 zphasefinal 驱动
schedule function pubb:zone/phase_final 1t
scoreboard players set state rims_game 5
# cue 4：最终阶段开始
function rims:music/pubg_final
