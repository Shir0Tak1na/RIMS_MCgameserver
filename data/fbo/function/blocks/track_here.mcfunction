# 在玩家刚放置的白色羊毛处创建追踪标记；初始计数 100 tick（5 秒），由 blocks/tick 每 tick 递减。
summon minecraft:marker ~ ~ ~ {Tags:["fbo_wool_tracked","fbo_wool_new"]}
scoreboard players set @e[type=minecraft:marker,tag=fbo_wool_new] fbo_wool_age 100
tag @e[type=minecraft:marker,tag=fbo_wool_new] remove fbo_wool_new
