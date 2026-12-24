clear @a[tag=swon_participant,distance=0..] minecraft:paper[minecraft:custom_data~{swon_alliance:1b}]
team leave @a[tag=swon_participant,distance=0..]
# 队伍名来自邀请者 trace_id；遍历本局编号，连离线玩家的动态队伍也一起删除
scoreboard players set #alliance_cleanup_id swon_tmp 1
execute store result storage swon:runtime alliance.id int 1 run scoreboard players get #alliance_cleanup_id swon_tmp
execute if score #next swon_id matches 1.. run function swon:disaster/effects/add/alliance/cleanup_team with storage swon:runtime alliance
