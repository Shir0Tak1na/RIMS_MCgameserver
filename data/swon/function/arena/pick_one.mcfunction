execute store result score #w swon_map run data get storage swon:arena queue[0].w
execute if score #mg_r swon_map <= #w swon_map run function swon:arena/pick_hit
execute if score #hit swon_map matches 0 run scoreboard players operation #mg_r swon_map -= #w swon_map
execute if score #hit swon_map matches 0 run data remove storage swon:arena queue[0]
execute if score #hit swon_map matches 0 if data storage swon:arena queue[0] run function swon:arena/pick_one
