# 提交已存 next_plan：记录本次缩圈的起点/目标与时长。若已在缩圈或没有计划则不动作。
execute if score #z_shrinking zone_state matches 1 run return 0
execute unless score #z_has_plan zone_state matches 1 run return 0
scoreboard players set #z_shrinking zone_state 1
scoreboard players set #z_t zone_state 0
scoreboard players operation #z_sx zone_state = #z_cx zone_state
scoreboard players operation #z_sz zone_state = #z_cz zone_state
scoreboard players operation #z_ss zone_state = #z_s zone_state
# 目标中心（×1000）= (2*plan_bx+1)*500
scoreboard players operation #z_tx zone_state = #z_plan_bx zone_state
scoreboard players operation #z_tx zone_state *= #c2 zone_calc
scoreboard players add #z_tx zone_state 1
scoreboard players operation #z_tx zone_state *= #c500 zone_calc
scoreboard players operation #z_tz zone_state = #z_plan_bz zone_state
scoreboard players operation #z_tz zone_state *= #c2 zone_calc
scoreboard players add #z_tz zone_state 1
scoreboard players operation #z_tz zone_state *= #c500 zone_calc
scoreboard players operation #z_ts zone_state = #z_plan_s zone_state
scoreboard players operation #z_ts zone_state *= #c1000 zone_calc
# 时长固定：普通阶段 cfg_s(tier-1)*20；Deathmatch 固定 1200t（缩到 0×0）
execute if score #z_tier zone_state matches 1 run scoreboard players operation #z_T zone_state = cfg_s0 rims_cfg
execute if score #z_tier zone_state matches 2 run scoreboard players operation #z_T zone_state = cfg_s1 rims_cfg
execute if score #z_tier zone_state matches 3 run scoreboard players operation #z_T zone_state = cfg_s2 rims_cfg
execute if score #z_tier zone_state matches 4 run scoreboard players operation #z_T zone_state = cfg_s3 rims_cfg
execute if score #z_tier zone_state matches 5 run scoreboard players operation #z_T zone_state = cfg_s4 rims_cfg
execute if score #z_tier zone_state matches ..5 run scoreboard players operation #z_T zone_state *= #c20 zone_calc
execute if score #z_tier zone_state matches 6 run scoreboard players set #z_T zone_state 1200
# 兼容旧 phase0/phase_final 的进度条计数；真正推进由本引擎每 tick 插值
scoreboard players operation phase0_time safe_zone = #z_T zone_state
execute store result bossbar phase_bar0 max run scoreboard players get #z_T zone_state
scoreboard players operation #shrink_red safe_zone = #z_T zone_state
scoreboard players operation #shrink_red safe_zone /= #two safe_zone
scoreboard players operation #shrink_red safe_zone /= #two safe_zone
