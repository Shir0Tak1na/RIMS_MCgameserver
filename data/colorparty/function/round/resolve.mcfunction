execute unless score state cp_state matches 4 run return 0
function colorparty:arena/restore
function colorparty:round/count_alive
execute if score #alive cp_tmp matches 0 run function colorparty:game/draw
execute if score #alive cp_tmp matches 1 run function colorparty:game/win
execute if score #alive cp_tmp matches 2.. run function colorparty:round/next
