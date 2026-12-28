execute if score @s rx_trap_type matches 1 run function pubb:trap/apply/mine
execute if score @s rx_trap_type matches 2 run function pubb:trap/apply/pitfall
execute if score @s rx_trap_type matches 3 run function pubb:trap/apply/dread
execute if score @s rx_trap_type matches 4 run function pubb:trap/apply/reveal
function pubb:trap/cleanup/triggered
