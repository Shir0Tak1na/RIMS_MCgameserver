execute if score #build_wait cp_tmp matches 1.. run scoreboard players remove #build_wait cp_tmp 1
execute if score #build_wait cp_tmp matches 1.. run return 0
execute if score state cp_state matches 2 run return 0
execute if score #build_wait cp_tmp matches 0 run function colorparty:game/start_build
execute if score state cp_state matches 2 run return 0
execute if score #build_wait cp_tmp matches 0 run return 0
function colorparty:game/gen_tick
