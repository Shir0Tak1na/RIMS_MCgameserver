execute if score #build_wait br_tmp matches 1.. run scoreboard players remove #build_wait br_tmp 1
execute if score #build_wait br_tmp matches 1.. run return 0
execute if score #build_wait br_tmp matches 0 run function bridge:game/start_build
