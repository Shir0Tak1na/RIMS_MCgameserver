# 每 tick 由 pubb:zone/tick 驱动；用四条边的起止值分别插值，保证实际判定边界只向内。
execute unless score #z_run zone_state matches 1 run return 0
execute unless score #z_shrinking zone_state matches 1 run return 0
scoreboard players add #z_t zone_state 1
execute if score #z_t zone_state >= #z_T zone_state run function pubb:zone/shrink/finish
execute if score #z_t zone_state >= #z_T zone_state run return 1
# 起始四边（×1000）：L/R/B/T = C ∓ S/2
scoreboard players operation #e_h0 zone_calc = #z_ss zone_state
scoreboard players operation #e_h0 zone_calc /= #c2 zone_calc
scoreboard players operation #e_l0 zone_calc = #z_sx zone_state
scoreboard players operation #e_l0 zone_calc -= #e_h0 zone_calc
scoreboard players operation #e_r0 zone_calc = #z_sx zone_state
scoreboard players operation #e_r0 zone_calc += #e_h0 zone_calc
scoreboard players operation #e_b0 zone_calc = #z_sz zone_state
scoreboard players operation #e_b0 zone_calc -= #e_h0 zone_calc
scoreboard players operation #e_t0 zone_calc = #z_sz zone_state
scoreboard players operation #e_t0 zone_calc += #e_h0 zone_calc
# 目标四边
scoreboard players operation #e_h1 zone_calc = #z_ts zone_state
scoreboard players operation #e_h1 zone_calc /= #c2 zone_calc
scoreboard players operation #e_l1 zone_calc = #z_tx zone_state
scoreboard players operation #e_l1 zone_calc -= #e_h1 zone_calc
scoreboard players operation #e_r1 zone_calc = #z_tx zone_state
scoreboard players operation #e_r1 zone_calc += #e_h1 zone_calc
scoreboard players operation #e_b1 zone_calc = #z_tz zone_state
scoreboard players operation #e_b1 zone_calc -= #e_h1 zone_calc
scoreboard players operation #e_t1 zone_calc = #z_tz zone_state
scoreboard players operation #e_t1 zone_calc += #e_h1 zone_calc
# 各边向内位移量（嵌套约束保证 >=0）
scoreboard players operation #e_dl zone_calc = #e_l1 zone_calc
scoreboard players operation #e_dl zone_calc -= #e_l0 zone_calc
scoreboard players operation #e_dr zone_calc = #e_r0 zone_calc
scoreboard players operation #e_dr zone_calc -= #e_r1 zone_calc
scoreboard players operation #e_db zone_calc = #e_b1 zone_calc
scoreboard players operation #e_db zone_calc -= #e_b0 zone_calc
scoreboard players operation #e_dt zone_calc = #e_t0 zone_calc
scoreboard players operation #e_dt zone_calc -= #e_t1 zone_calc
# 单调位移：左/上边 += floor(delta*t/T)，右/下边 -= floor(delta*t/T)
scoreboard players operation #e_inc zone_calc = #e_dl zone_calc
scoreboard players operation #e_inc zone_calc *= #z_t zone_state
scoreboard players operation #e_inc zone_calc /= #z_T zone_state
scoreboard players operation #e_l zone_calc = #e_l0 zone_calc
scoreboard players operation #e_l zone_calc += #e_inc zone_calc
scoreboard players operation #e_inc zone_calc = #e_dr zone_calc
scoreboard players operation #e_inc zone_calc *= #z_t zone_state
scoreboard players operation #e_inc zone_calc /= #z_T zone_state
scoreboard players operation #e_r zone_calc = #e_r0 zone_calc
scoreboard players operation #e_r zone_calc -= #e_inc zone_calc
scoreboard players operation #e_inc zone_calc = #e_db zone_calc
scoreboard players operation #e_inc zone_calc *= #z_t zone_state
scoreboard players operation #e_inc zone_calc /= #z_T zone_state
scoreboard players operation #e_b zone_calc = #e_b0 zone_calc
scoreboard players operation #e_b zone_calc += #e_inc zone_calc
scoreboard players operation #e_inc zone_calc = #e_dt zone_calc
scoreboard players operation #e_inc zone_calc *= #z_t zone_state
scoreboard players operation #e_inc zone_calc /= #z_T zone_state
scoreboard players operation #e_t zone_calc = #e_t0 zone_calc
scoreboard players operation #e_t zone_calc -= #e_inc zone_calc
# 由四边反推中心/边长，写入权威 current
scoreboard players operation #z_s zone_state = #e_r zone_calc
scoreboard players operation #z_s zone_state -= #e_l zone_calc
scoreboard players operation #z_cx zone_state = #e_l zone_calc
scoreboard players operation #e_half zone_calc = #z_s zone_state
scoreboard players operation #e_half zone_calc /= #c2 zone_calc
scoreboard players operation #z_cx zone_state += #e_half zone_calc
scoreboard players operation #z_cz zone_state = #e_b zone_calc
scoreboard players operation #e_hz zone_calc = #e_t zone_calc
scoreboard players operation #e_hz zone_calc -= #e_b zone_calc
scoreboard players operation #e_hz zone_calc /= #c2 zone_calc
scoreboard players operation #z_cz zone_state += #e_hz zone_calc
function pubb:zone/area/bounds
function pubb:zone/area/sync_legacy
