execute if score #state swon_state matches 0 run return 0
scoreboard players set #state swon_state 5
tellraw @a {"text":"[天弃之子] 所有参赛者同时出局，本局平局。","color":"gray"}
execute as @a[tag=swon_participant] run tellraw @a [{"selector":"@s","color":"gray"},{"text":" 存活 ","color":"gray"},{"score":{"name":"@s","objective":"swon_life"},"color":"aqua"},{"text":" 秒。","color":"gray"}]
function swon:disaster/cleanup_all
function swon:game/finish
