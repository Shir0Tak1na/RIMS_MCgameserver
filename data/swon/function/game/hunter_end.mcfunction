# 猎杀者（add/hunter）被淘汰：本局立即结束，角色不转移给下一名玩家（用户 2026-12-19 决定）
execute if score #state swon_state matches 0 run return 0
scoreboard players set #state swon_state 5
title @a title {"text":"猎杀者已陨落","color":"gold","bold":true}
title @a subtitle {"text":"本局结束 · 角色不再转移","color":"yellow"}
tellraw @a {"text":"[天弃之子] 猎杀者已被淘汰，本局立即结束。","color":"gold"}
execute as @a[tag=swon_participant] run tellraw @s [{"selector":"@s","color":"gray"},{"text":" 存活 ","color":"gray"},{"score":{"name":"@s","objective":"swon_life"},"color":"aqua"},{"text":" 秒。","color":"gray"}]
function swon:disaster/cleanup_all
function swon:game/finish
