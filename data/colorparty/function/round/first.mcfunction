scoreboard players set round cp_round 1
execute as @a[tag=cp_joined] run tag @s add cp_alive
execute as @a[tag=cp_alive] run function colorparty:player/tp_random
function colorparty:round/start
