# 报名播报里的 [点击报名] 按钮：按当前计划槽的玩法分发到对应报名入口
execute unless score plan_phase rims_plan matches 2..5 run tellraw @s {"text":"[RIMS] 当前没有进行中的报名；等待管理员开启，或使用对应玩法的 join 命令预报名。","color":"gray"}
execute unless score plan_phase rims_plan matches 2..5 run return 0
execute if score plan_game rims_plan matches 1 run function pubb:join
execute if score plan_game rims_plan matches 2 run function bridge:join
execute if score plan_game rims_plan matches 3 run function colorparty:join
execute if score plan_game rims_plan matches 4 run function swon:join
execute if score plan_game rims_plan matches 5 run function fbo:join
# Duel：先进入报名模式选择（正常单挑 / 观战位），点击模式后才自动写入统一报名
execute if score plan_game rims_plan matches 7 run function duel:join
# 当前计划若不属于上述已接入统一报名的玩法（异常残留），给出中性提示。
execute unless score plan_game rims_plan matches 1..5 unless score plan_game rims_plan matches 7 run tellraw @s {"text":"[RIMS] 当前玩法未开放统一报名。","color":"gray"}
