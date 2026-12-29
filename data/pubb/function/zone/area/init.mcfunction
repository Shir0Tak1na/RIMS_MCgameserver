# 新一局：初始化权威区域状态（记分板 objective zone_state）
# 本函数只由 pubb:zone/setup 调用；外部模块不得直接改这些值。
scoreboard players reset * zone_state
scoreboard players reset * zone_calc
scoreboard players reset * zone_exposure
scoreboard players reset * zone_join
# 常量（zone_calc 为纯临时/常量 objective）
scoreboard players set #cneg1 zone_calc -1
scoreboard players set #c2 zone_calc 2
scoreboard players set #c20 zone_calc 20
scoreboard players set #c5 zone_calc 5
scoreboard players set #c8 zone_calc 8
scoreboard players set #c10 zone_calc 10
scoreboard players set #c100 zone_calc 100
scoreboard players set #c240 zone_calc 240
scoreboard players set #c500 zone_calc 500
scoreboard players set #c1000 zone_calc 1000
scoreboard players set #c2000 zone_calc 2000
scoreboard players set #c4000 zone_calc 4000
scoreboard players set #c8000 zone_calc 8000
scoreboard players set #c16000 zone_calc 16000
scoreboard players set #z_init zone_state 1
scoreboard players set #z_run zone_state 0
scoreboard players set #z_shrinking zone_state 0
scoreboard players set #z_has_plan zone_state 0
scoreboard players set #z_plan_fb zone_state 0
scoreboard players set #z_final_lock zone_state 0
# 初始中心 c ∈ [-120,119]，X/Z 独立均匀抽取；实际中心为 c+0.5
execute store result score #z_anchor_x zone_state run random value -120..119
execute store result score #z_anchor_z zone_state run random value -120..119
# 实际中心 ×1000：C = (2c+1)*500
scoreboard players operation #z_tmp1 zone_calc = #z_anchor_x zone_state
scoreboard players operation #z_tmp1 zone_calc *= #c2 zone_calc
scoreboard players add #z_tmp1 zone_calc 1
scoreboard players operation #z_tmp1 zone_calc *= #c500 zone_calc
scoreboard players operation #z_cx zone_state = #z_tmp1 zone_calc
scoreboard players operation #z_tmp1 zone_calc = #z_anchor_z zone_state
scoreboard players operation #z_tmp1 zone_calc *= #c2 zone_calc
scoreboard players add #z_tmp1 zone_calc 1
scoreboard players operation #z_tmp1 zone_calc *= #c500 zone_calc
scoreboard players operation #z_cz zone_state = #z_tmp1 zone_calc
# 初始边长 481，档位 1（D0 = 0.1）
scoreboard players set #z_s zone_state 481000
scoreboard players set #z_tier zone_state 1
function pubb:zone/damage/set_base
# 对局编号：离线玩家的旧分数/旧 tag 靠 zone_join 与本局编号区分
scoreboard players add #match zone_id 1
scoreboard players operation #z_match zone_state = #match zone_id
function pubb:zone/area/bounds
function pubb:zone/area/sync_legacy
# 当前中心确定后立即前向规划下一阶段
function pubb:zone/planner/calculate
