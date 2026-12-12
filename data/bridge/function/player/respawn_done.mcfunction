gamemode survival @s
execute if entity @s[tag=br_red] run tp @s -851.5 85 -290.5 0 0
execute if entity @s[tag=br_blue] run tp @s -851.5 85 -218.5 180 0
tag @s remove br_respawning
tag @s add br_alive
function bridge:kit/give
effect give @s minecraft:resistance 3 4 true
effect give @s minecraft:fire_resistance 3 0 true
title @s subtitle {"text":"3 秒出生保护","color":"gray"}
title @s title {"text":"RESPAWN","color":"green","bold":true}
