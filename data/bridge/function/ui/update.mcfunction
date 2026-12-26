scoreboard players set #20 br_tmp 20
execute if score timer br_time matches ..-1 run scoreboard players set timer br_time 0
scoreboard players operation #sec br_time = timer br_time
scoreboard players operation #sec br_time /= #20 br_tmp
scoreboard players operation 目标分 br_score = target_goals br_cfg

execute if score #max br_tmp matches 0 run scoreboard players set #max br_tmp 1
execute store result bossbar bridge:match max run scoreboard players get #max br_tmp
execute store result bossbar bridge:match value run scoreboard players get timer br_time
bossbar set bridge:match players @a
# 只有进入对局（game/go、回合推进）才刷新；此刻解除 setup 在大厅期的隐藏，显示对局进度条
bossbar set bridge:match visible true

execute if score #overtime br_tmp matches 1 run bossbar set bridge:match name {"text":"加时赛  |  红 ","color":"gold","extra":[{"score":{"name":"红队","objective":"br_score"}},{"text":"  :  ","color":"gray"},{"score":{"name":"蓝队","objective":"br_score"}},{"text":"  |  先得分者胜","color":"yellow"}]}
execute unless score #overtime br_tmp matches 1 if score time_limit br_cfg matches 1.. run bossbar set bridge:match name {"text":"红 ","color":"red","extra":[{"score":{"name":"红队","objective":"br_score"}},{"text":"  :  ","color":"gray"},{"score":{"name":"蓝队","objective":"br_score"}},{"text":"   |   ","color":"dark_gray"},{"text":"剩余 ","color":"yellow"},{"score":{"name":"#sec","objective":"br_time"}},{"text":" 秒","color":"yellow"}]}
execute unless score #overtime br_tmp matches 1 if score time_limit br_cfg matches 0 run bossbar set bridge:match name {"text":"红 ","color":"red","extra":[{"score":{"name":"红队","objective":"br_score"}},{"text":"  :  ","color":"gray"},{"score":{"name":"蓝队","objective":"br_score"}}]}
