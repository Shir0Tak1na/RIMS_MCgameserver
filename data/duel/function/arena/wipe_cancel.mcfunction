# 取消正在进行的分 tick 清场（幂等）
schedule clear duel:arena/wipe_step
scoreboard players set #wipe_active duel_tmp 0
scoreboard players set #wipe_cb duel_tmp 0
