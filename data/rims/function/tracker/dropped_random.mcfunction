execute store result storage rims:tracker x int 1 run random value -1000000..1000000
execute store result storage rims:tracker y int 1 run random value 0..320
execute store result storage rims:tracker z int 1 run random value -1000000..1000000
$data modify entity @s Item.components."minecraft:lodestone_tracker" set value {target:{dimension:"minecraft:overworld",pos:[I;$(x),$(y),$(z)]},tracked:true}
