execute unless score state cp_state matches 1.. run return 0
execute if score state cp_state matches 1 run function colorparty:game/build_tick
execute if score state cp_state matches 2 run function colorparty:game/countdown_tick
execute if score state cp_state matches 3 run function colorparty:round/tick
execute if score state cp_state matches 4 run function colorparty:round/fall_tick
execute if score state cp_state matches 5 run function colorparty:round/resolve_tick
execute if score state cp_state matches 6 run function colorparty:game/over_tick
function colorparty:ui/tick
