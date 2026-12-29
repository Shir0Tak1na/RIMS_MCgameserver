# 送回单挑选手到主世界并清空对局状态与 trace 追踪
clear @s
effect clear @s
function duel:game/restore_gamemode
effect give @s minecraft:instant_health 1 10 true
effect give @s minecraft:saturation 1 10 true
tag @s remove trace_on
tag @s remove duel_fighter
tag @s remove duel_p1
tag @s remove duel_p2
tag @s remove duel_winner
tag @s remove duel_loser
advancement revoke @s only duel:trace/attack
advancement revoke @s only duel:trace/hurt
function duel:lobby/return_pos
scoreboard players reset @s duel_match
scoreboard players reset @s duel_gm
scoreboard players reset @s duel_bolt
scoreboard players reset @s duel_bolt_off
scoreboard players reset @s duel_bolt_sel
