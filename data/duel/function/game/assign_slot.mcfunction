# 随机给两位参赛者分配槽位 1(duel_p1) / 2(duel_p2)
scoreboard players add #slot_idx duel_tmp 1
scoreboard players operation @s duel_slot = #slot_idx duel_tmp
execute if score @s duel_slot matches 1 run tag @s add duel_p1
execute if score @s duel_slot matches 2 run tag @s add duel_p2
