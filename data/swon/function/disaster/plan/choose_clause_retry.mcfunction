# 竞技抽到 clause/seer：删掉刚 append 的那条并重抽，直到不是 seer（每次 1/8 概率）
execute store result score #clause_count swon_tmp run data get storage swon:runtime plan.entries
scoreboard players remove #clause_count swon_tmp 1
execute store result storage swon:runtime clause_retry.index int 1 run scoreboard players get #clause_count swon_tmp
function swon:disaster/plan/choose_clause_retry_remove with storage swon:runtime clause_retry
function swon:disaster/plan/choose_clause
