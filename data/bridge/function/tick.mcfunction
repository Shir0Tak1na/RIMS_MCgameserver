# 战桥每 tick 主循环：只在非空闲状态工作
execute unless score state br_state matches 1.. run return 0
execute if score state br_state matches 1 run function bridge:game/build_tick
execute if score state br_state matches 2 run function bridge:game/countdown_tick
execute if score state br_state matches 3 run function bridge:game/play_tick
execute if score state br_state matches 4 run function bridge:game/reset_tick
execute if score state br_state matches 5 run function bridge:game/over_tick
