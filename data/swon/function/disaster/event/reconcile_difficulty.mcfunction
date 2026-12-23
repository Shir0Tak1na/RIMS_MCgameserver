# 没有尸潮类灾害时回到本局原难度；没有快照的手动调用仍默认普通
scoreboard players set #mob_difficulty swon_tmp 2
execute if score #world_saved swon_tmp matches 1 run scoreboard players operation #mob_difficulty swon_tmp = #old_difficulty swon_tmp
execute if data storage swon:runtime active[{id:"main/zombie_tide",tier:1}] run scoreboard players set #mob_difficulty swon_tmp 1
execute if data storage swon:runtime active[{id:"main/necro_fest",tier:1}] run scoreboard players set #mob_difficulty swon_tmp 1
execute if data storage swon:runtime active[{id:"main/zombie_tide",tier:2}] run scoreboard players set #mob_difficulty swon_tmp 2
execute if data storage swon:runtime active[{id:"main/necro_fest",tier:2}] run scoreboard players set #mob_difficulty swon_tmp 2
execute if data storage swon:runtime active[{id:"main/zombie_tide",tier:3}] run scoreboard players set #mob_difficulty swon_tmp 3
execute if data storage swon:runtime active[{id:"main/necro_fest",tier:3}] run scoreboard players set #mob_difficulty swon_tmp 3
execute if score #mob_difficulty swon_tmp matches 0 run difficulty peaceful
execute if score #mob_difficulty swon_tmp matches 1 run difficulty easy
execute if score #mob_difficulty swon_tmp matches 2 run difficulty normal
execute if score #mob_difficulty swon_tmp matches 3.. run difficulty hard
