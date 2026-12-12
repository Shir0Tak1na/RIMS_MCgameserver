execute store result score #x cp_tmp run random value 2312..2366
execute store result score #z cp_tmp run random value -28..27
execute store result storage colorparty:tp x int 1 run scoreboard players get #x cp_tmp
execute store result storage colorparty:tp z int 1 run scoreboard players get #z cp_tmp
function colorparty:player/tp_random_at with storage colorparty:tp
