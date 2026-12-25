# 自己的报名/备场计划仍在途：走通用取消，由 bridge:plan/abort 清理并释放槽位。
# 入场后计划槽已经释放，这里只中止自己的对局，不再无条件 release 其他玩法的计划。
execute if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan matches 2 run return run function rims:plan/cancel
# 空闲时是纯停机命令：不再清理其他正在报名/开场的玩法或停掉它们的音乐
execute unless score state br_state matches 1..5 run tellraw @s {"text":"[战桥] 当前没有进行中的对局或报名。","color":"gray"}
execute unless score state br_state matches 1..5 run return 0
execute in bridge:arena run function bridge:stop_impl
