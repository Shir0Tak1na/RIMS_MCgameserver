data modify storage pubb:tracker dim set value "pubb:arena"
execute at @s if dimension minecraft:overworld run data modify storage pubb:tracker dim set value "minecraft:overworld"
execute at @s if dimension minecraft:the_nether run data modify storage pubb:tracker dim set value "minecraft:the_nether"
execute at @s if dimension minecraft:the_end run data modify storage pubb:tracker dim set value "minecraft:the_end"
execute store result storage pubb:tracker x int 1 run scoreboard players get @s tracker_tx
execute store result storage pubb:tracker y int 1 run scoreboard players get @s tracker_ty
execute store result storage pubb:tracker z int 1 run scoreboard players get @s tracker_tz
function pubb:tracker/apply
