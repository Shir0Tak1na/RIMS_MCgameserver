# 第一阶段抽主刑；之后只在旧主刑结束后续抽，正常主刑不会同时叠两个
function swon:disaster/plan/roll_main
# 每阶段只抽一项：按 cfg_medium（百分比）二选一，默认 50 与旧版 50/50 一致
# 1..100 <= cfg_medium → 条款；否则附加刑（0 = 必出附加刑，100 = 必出条款）
execute store result score #chance swon_tmp run random value 1..100
execute if score #chance swon_tmp <= cfg_medium swon_cfg run function swon:disaster/plan/choose_clause
execute if score #chance swon_tmp > cfg_medium swon_cfg run function swon:disaster/plan/choose_add_phase
