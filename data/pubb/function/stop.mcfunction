# 自己的报名/备场计划仍在途：走通用取消，由 pubb:plan/abort 清理并释放槽位。
# 入场后计划槽已经释放，这里只中止自己的对局，不再无条件 release 其他玩法的计划。
execute if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan matches 1 run return run function rims:plan/cancel
# 空闲时停手：不广播、不改 gamerule、不碰其他玩法正在播放的音乐
execute unless score state rims_game matches 1..7 run tellraw @s {"text":"[Game] 当前没有进行中的 PUBB 对局或报名。","color":"gray"}
execute unless score state rims_game matches 1..7 run return 0
function pubb:game/stop
# 报名失败静默标记只属于本次取消；清理掉，避免影响下一次正常停止提示
scoreboard players set #abort_silent rims_signup 0
