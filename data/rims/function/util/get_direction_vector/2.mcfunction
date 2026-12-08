scoreboard objectives add var dummy Var

execute store result score x2 var run data get entity @s Pos[0] 1000
execute store result score y2 var run data get entity @s Pos[1] 1000
execute store result score z2 var run data get entity @s Pos[2] 1000

scoreboard players operation x2 var -= x1 var
scoreboard players operation y2 var -= y1 var
scoreboard players operation z2 var -= z1 var

data modify storage generic:data output.direction_vector set value [0d,0d,0d]

execute store result storage generic:data output.direction_vector[0] double 0.001 run scoreboard players get x2 var
execute store result storage generic:data output.direction_vector[1] double 0.001 run scoreboard players get y2 var
execute store result storage generic:data output.direction_vector[2] double 0.001 run scoreboard players get z2 var

kill @s
