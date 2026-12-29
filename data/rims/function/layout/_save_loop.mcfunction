execute unless data storage rims:layout work.list[0] run return 0
execute if data storage rims:layout work.list[0].components."minecraft:custom_data".rims_layout_key run function rims:layout/_save_one
data remove storage rims:layout work.list[0]
function rims:layout/_save_loop
