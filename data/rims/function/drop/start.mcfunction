# 全服空投入口。重复调用会重来一次（旧状态先清掉）。
# 调用链：start → drop_wait 倒计时 60 tick → launch → scatter → 玩家滑翔 → land → 全落 end
function rims:drop/stop
# 鞘翅改到 drop/launch 最后一次清空后再发，避免大厅 3 秒里把东西塞进背包
scoreboard players set drop_timer rims_drop 3600
scoreboard players set drop_active rims_drop 0
scoreboard players set drop_wait rims_drop 60
title @a subtitle {"text":"3 秒后空投","color":"gold"}
title @a title {"text":"准备","color":"gold","bold":true}
