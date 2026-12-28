# 以得分玩家（攻击者）为 @s 执行：加 1 分并反馈。
# 管理员调试局：只允许调用者得分，确保开局自动获得的 1 分始终是全场唯一最高分。
execute if score #debug fbo_tmp matches 1 unless entity @s[tag=fbo_debug_admin] run return 0
scoreboard players add @s fbo_score 1
title @s title {"text":"+1 分","color":"green","bold":true}
title @s subtitle {"text":"把对手打下了虚空！","color":"gray"}
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"selector":"@a[tag=fbo_fall_victim]"},{"text":" 被击落！","color":"red"},{"selector":"@s"},{"text":" +1 分（当前 ","color":"yellow"},{"score":{"name":"@s","objective":"fbo_score"},"color":"aqua"},{"text":" 分）","color":"yellow"}]
