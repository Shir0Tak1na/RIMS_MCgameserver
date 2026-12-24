# to_top 结算：取参赛者最高分；最高分 >0 的玩家获胜，同分并列，无人得分则平局。
scoreboard players set #top_best fbo_tmp 0
execute as @a[tag=fbo_participant] if score @s fbo_score > #top_best fbo_tmp run scoreboard players operation #top_best fbo_tmp = @s fbo_score
execute as @a[tag=fbo_participant] if score @s fbo_score = #top_best fbo_tmp if score #top_best fbo_tmp matches 1.. run tag @s add fbo_winner
execute store result score #top_winner_count fbo_tmp run execute if entity @a[tag=fbo_winner]
execute if score #top_winner_count fbo_tmp matches 1.. run scoreboard players add @a[tag=fbo_winner] fbo_wins 1
execute if score #top_winner_count fbo_tmp matches 1 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"to_top 胜者：","color":"gold"},{"selector":"@a[tag=fbo_winner]"},{"text":"，以 ","color":"gold"},{"score":{"name":"#top_best","objective":"fbo_tmp"},"color":"yellow"},{"text":" 分获胜！","color":"gold"}]
execute if score #top_winner_count fbo_tmp matches 2.. run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"to_top 并列胜者：","color":"gold"},{"selector":"@a[tag=fbo_winner]"},{"text":"，同为 ","color":"gold"},{"score":{"name":"#top_best","objective":"fbo_tmp"},"color":"yellow"},{"text":" 分！","color":"gold"}]
execute if score #top_winner_count fbo_tmp matches 0 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"to_top 时间到，本局无人得分，平局。","color":"yellow"}]
execute if score #top_winner_count fbo_tmp matches 1.. run title @a[tag=fbo_winner] title {"text":"VICTORY","color":"gold","bold":true}
execute if score #top_winner_count fbo_tmp matches 1.. run title @a[tag=fbo_winner] subtitle {"text":"to_top 最高分！","color":"yellow"}
execute if score #top_winner_count fbo_tmp matches 2.. run title @a[tag=fbo_winner] subtitle {"text":"to_top 并列最高分！","color":"yellow"}
execute if score #top_winner_count fbo_tmp matches 0 run title @a[tag=fbo_participant] title {"text":"DRAW","color":"gray","bold":true}
# 恢复 RIMS 默认 HUD 侧栏（与 bridge/colorparty 的清理约定一致）；若未安装原 HUD 则侧栏为空。
scoreboard objectives setdisplay sidebar rims_hud
