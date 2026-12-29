# 送回观战者到主世界
tag @s remove duel_spec
function duel:game/restore_gamemode
function duel:lobby/return_pos
scoreboard players reset @s duel_match
scoreboard players reset @s duel_gm
scoreboard players reset @s duel_bolt
scoreboard players reset @s duel_bolt_off
scoreboard players reset @s duel_bolt_sel
