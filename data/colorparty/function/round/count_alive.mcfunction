scoreboard players set #alive cp_tmp 0
execute as @a[tag=cp_alive] run scoreboard players add #alive cp_tmp 1
scoreboard players operation 存活 cp_hud = #alive cp_tmp
scoreboard players operation 回合 cp_hud = round cp_round
