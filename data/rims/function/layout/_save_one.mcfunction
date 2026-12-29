execute store result score #slot rims_layout run data get storage rims:layout work.list[0].Slot 1
execute unless score #slot rims_layout matches 0..35 run return 0
function rims:layout/slot_to_name
data modify storage rims:layout work.key set from storage rims:layout work.list[0].components."minecraft:custom_data".rims_layout_key
function rims:layout/_put_map with storage rims:layout work
