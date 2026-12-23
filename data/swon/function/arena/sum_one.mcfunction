execute store result score #w swon_map run data get storage swon:arena sumq[0].w
execute if score #w swon_map matches 1.. run scoreboard players operation #mg_total swon_map += #w swon_map
data remove storage swon:arena sumq[0]
execute if data storage swon:arena sumq[0] run function swon:arena/sum_one
