# 管理员调试 to_death：10 秒到点后无视存活人数，调用者固定成为胜者并加 1 胜场。
execute if score #debug fbo_tmp matches 1 run tag @a[tag=fbo_debug_admin] add fbo_winner
execute if score #debug fbo_tmp matches 1 run scoreboard players add @a[tag=fbo_winner] fbo_wins 1
execute if score #debug fbo_tmp matches 1 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"调试 to_death：10 秒到点，调用者 ","color":"gold"},{"selector":"@a[tag=fbo_winner]"},{"text":" 获胜！","color":"gold"}]
execute if score #debug fbo_tmp matches 1 run title @a[tag=fbo_winner] title {"text":"VICTORY","color":"gold","bold":true}
execute if score #debug fbo_tmp matches 1 run title @a[tag=fbo_winner] subtitle {"text":"调试 to_death · 10 秒到点","color":"yellow"}
# 正常 to_death 结算：1 人存活则获胜，0 人则平局。
execute if score #debug fbo_tmp matches 0 if score #alive fbo_tmp matches 1 run tag @a[tag=fbo_alive] add fbo_winner
execute if score #debug fbo_tmp matches 0 if score #alive fbo_tmp matches 1 run scoreboard players add @a[tag=fbo_winner] fbo_wins 1
execute if score #debug fbo_tmp matches 0 if score #alive fbo_tmp matches 0 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"本局平局：没有人留到最后。","color":"yellow"}]
execute if score #debug fbo_tmp matches 0 if score #alive fbo_tmp matches 1 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"胜者：","color":"gold"},{"selector":"@a[tag=fbo_winner]"},{"text":"！","color":"gold"}]
execute if score #debug fbo_tmp matches 0 if score #alive fbo_tmp matches 1 run title @a[tag=fbo_winner] title {"text":"VICTORY","color":"gold","bold":true}
execute if score #debug fbo_tmp matches 0 if score #alive fbo_tmp matches 1 run title @a[tag=fbo_winner] subtitle {"text":"你把其他人都击落了！","color":"yellow"}
execute if score #debug fbo_tmp matches 0 if score #alive fbo_tmp matches 0 run title @a[tag=fbo_participant] title {"text":"DRAW","color":"gray","bold":true}
