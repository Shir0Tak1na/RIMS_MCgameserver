bossbar remove bridge:match
bossbar add bridge:match {"text":"战桥"}
bossbar set bridge:match color white
bossbar set bridge:match style progress
bossbar set bridge:match players @a
bossbar set bridge:match visible true
scoreboard objectives setdisplay sidebar br_score
scoreboard players set #20 br_tmp 20
scoreboard players set 红队 br_score 0
scoreboard players set 蓝队 br_score 0
scoreboard players operation 目标分 br_score = target_goals br_cfg
