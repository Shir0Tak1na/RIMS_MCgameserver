# 战桥每 tick 主循环：只在非空闲状态工作
execute unless score state br_state matches 1.. run return 0
# 对局中途加入的人：没有队标又不是旁观 → 直接进观战，避免「透明玩家」
execute as @a[gamemode=!spectator,tag=!br_red,tag=!br_blue] run tag @s add br_spec
execute as @a[tag=br_spec,gamemode=!spectator] run tellraw @s {"text":"[战桥] 本局已开始，你现在是观战；下一局可以参赛。","color":"gray"}
execute as @a[tag=br_spec,gamemode=!spectator] run gamemode spectator @s
execute if score state br_state matches 1 run function bridge:game/build_tick
execute if score state br_state matches 2 run function bridge:game/countdown_tick
execute if score state br_state matches 3 run function bridge:game/play_tick
execute if score state br_state matches 4 run function bridge:game/reset_tick
execute if score state br_state matches 5 run function bridge:game/over_tick
