# 以受害者 @s 执行；#hit_att 是攻击者的 fbo_slot。不记自伤。
execute if score #hit_att fbo_tmp = @s fbo_slot run return 0
scoreboard players operation @s fbo_last_hit = #hit_att fbo_tmp
scoreboard players operation @s fbo_hit_time = #elapsed fbo_tmp
