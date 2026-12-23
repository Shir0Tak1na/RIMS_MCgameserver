# 新阶段 prepare 已锁定 plan.entries；每个阶段只向预知者揭示一次下一项主刑
execute if score #seer_phase swon_tmp = #phase swon_phase run return 0
scoreboard players operation #seer_phase swon_tmp = #phase swon_phase
execute store result score #seer_count swon_tmp run data get storage swon:runtime plan.entries
scoreboard players set #seer_index swon_tmp 0
scoreboard players set #seer_hit swon_tmp 0
execute unless data storage swon:runtime plan.entries[{cat:"main"}] as @a[tag=swon_seer] run tellraw @s {"text":"[预知者] 下一阶段没有主刑。","color":"gray"}
function swon:disaster/effects/clause/seer/scan
