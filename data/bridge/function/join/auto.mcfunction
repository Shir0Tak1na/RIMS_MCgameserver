# 随机分边（50/50），人数均衡交给 game/balance
execute store result score #side br_tmp run random value 0..1
execute if score #side br_tmp matches 0 run function bridge:join/auto_red
execute if score #side br_tmp matches 1 run function bridge:join/auto_blue
