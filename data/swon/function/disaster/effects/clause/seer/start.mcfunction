# clause/seer 启动逻辑
tag @a[tag=swon_alive] remove swon_seer
execute as @a[tag=swon_alive,sort=random,limit=1] run tag @s add swon_seer
# 只记录启动阶段；下一阶段计划生成后由 tick 揭示一次
scoreboard players operation #seer_phase swon_tmp = #phase swon_phase
