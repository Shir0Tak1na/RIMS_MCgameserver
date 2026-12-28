# 自己的报名/备场计划仍在途：走通用取消，由 colorparty:plan/abort 清理并释放槽位。
# 入场后计划槽已经释放，这里只中止自己的对局，不再无条件 release 其他玩法的计划。
execute if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan matches 3 run return run function rims:plan/cancel
# 空闲时是纯停机命令：不再清理其他正在报名/开场的玩法或停掉它们的音乐
execute unless score state cp_state matches 1..6 run tellraw @s {"text":"[色盲派对] 当前没有进行中的对局或报名。","color":"gray"}
execute unless score state cp_state matches 1..6 run return 0
execute in colorparty:arena run function colorparty:stop_impl
