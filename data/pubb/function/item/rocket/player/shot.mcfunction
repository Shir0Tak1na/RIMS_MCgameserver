advancement revoke @s only pubb:player/ext_shot
scoreboard players set #rx_hand rx_roll 0
function pubb:item/rocket/player/fire_main
execute if score #rx_hand rx_roll matches 0 run function pubb:item/rocket/player/fire_off
