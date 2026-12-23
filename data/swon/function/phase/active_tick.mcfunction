execute unless score #state swon_state matches 2 run return 0
scoreboard players remove #timer swon_timer 1
# 兜底：即使 #timer 被别处写乱，灾害时段也不会超过配置时长（到点强制结算）
scoreboard players add #phase_tick swon_tmp 1
scoreboard players operation #phase_limit swon_tmp = cfg_stage swon_cfg
scoreboard players operation #phase_limit swon_tmp *= #20 swon_tmp
execute if score #timer swon_timer matches ..0 run function swon:phase/end
execute if score #phase_tick swon_tmp >= #phase_limit swon_tmp run function swon:phase/end
