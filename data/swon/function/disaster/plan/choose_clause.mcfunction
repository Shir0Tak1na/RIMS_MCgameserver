data modify storage swon:runtime roll set value {max:7,cat:"clause",expires:999}
# 竞技模式的条款只持续当前阶段；标准、街机仍保持整局持续
execute if score cfg_mode swon_cfg matches 2 store result storage swon:runtime roll.expires int 1 run scoreboard players get #phase swon_phase
function swon:disaster/plan/choose with storage swon:runtime roll
# 2026-12-19 用户决定：竞技模式移除「预知者」（只持续当前阶段，等不到 #phase 变化后再揭示 → 无效）
execute if score cfg_mode swon_cfg matches 2 if data storage swon:runtime entry{id:"clause/seer"} run function swon:disaster/plan/choose_clause_retry
