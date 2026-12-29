execute unless data storage rims:layout work.list[0] run return 0
execute store result score #slot rims_layout run data get storage rims:layout work.list[0].Slot 1
execute if score #slot rims_layout matches 0..35 run function rims:layout/_restore_one
data remove storage rims:layout work.list[0]
function rims:layout/_restore_loop
