scoreboard objectives add var dummy Var
execute store result score x1 var run data get entity @s Pos[0] 1000
execute store result score y1 var run data get entity @s Pos[1] 1000
execute store result score z1 var run data get entity @s Pos[2] 1000

execute summon marker at @s run function rims:util/get_direction_vector/2
