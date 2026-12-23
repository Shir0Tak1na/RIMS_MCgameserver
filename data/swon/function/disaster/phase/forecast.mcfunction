# 预告：聊天框逐条播报本阶段锁定计划（不再占 title，把 title 留给灾害生效）
execute unless data storage swon:runtime plan.entries[0] run return 0
execute store result score #fc_count swon_tmp run data get storage swon:runtime plan.entries
scoreboard players set #fc_index swon_tmp 0
tellraw @a {"text":"[天弃之子] 本阶段灾害预告","color":"gold","bold":true}
function swon:disaster/phase/forecast_loop
