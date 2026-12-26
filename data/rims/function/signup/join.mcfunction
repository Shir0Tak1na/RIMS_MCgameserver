# 报名播报里的 [点击报名] 按钮：按当前计划槽的玩法分发到对应报名入口
execute unless score plan_phase rims_plan matches 2..5 run tellraw @s {"text":"[RIMS] 当前没有进行中的报名；等待管理员开启，或使用对应玩法的 join 命令预报名。","color":"gray"}
execute unless score plan_phase rims_plan matches 2..5 run return 0
execute if score plan_game rims_plan matches 1 run function pubb:join
execute if score plan_game rims_plan matches 2 run function bridge:join
execute if score plan_game rims_plan matches 3 run function colorparty:join
execute if score plan_game rims_plan matches 6 run function pit:join
execute unless score plan_game rims_plan matches 1..3 unless score plan_game rims_plan matches 6 run tellraw @s {"text":"[RIMS] 当前玩法的报名请使用该玩法自己的命令。","color":"gray"}
