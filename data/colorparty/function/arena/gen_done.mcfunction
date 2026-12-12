execute if score #ready cp_tmp matches 1 run return 0
scoreboard players set #best cp_tmp 1
scoreboard players operation #max cp_tmp = #c1 cp_count
execute if score #c2 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 2
execute if score #c2 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c2 cp_count
execute if score #c3 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 3
execute if score #c3 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c3 cp_count
execute if score #c4 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 4
execute if score #c4 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c4 cp_count
execute if score #c5 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 5
execute if score #c5 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c5 cp_count
execute if score #c6 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 6
execute if score #c6 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c6 cp_count
execute if score #c7 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 7
execute if score #c7 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c7 cp_count
execute if score #c8 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 8
execute if score #c8 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c8 cp_count
execute if score #c9 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 9
execute if score #c9 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c9 cp_count
execute if score #c10 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 10
execute if score #c10 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c10 cp_count
execute if score #c11 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 11
execute if score #c11 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c11 cp_count
execute if score #c12 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 12
execute if score #c12 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c12 cp_count
execute if score #c13 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 13
execute if score #c13 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c13 cp_count
execute if score #c14 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 14
execute if score #c14 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c14 cp_count
execute if score #c15 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 15
execute if score #c15 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c15 cp_count
execute if score #c16 cp_count > #max cp_tmp run scoreboard players set #best cp_tmp 16
execute if score #c16 cp_count > #max cp_tmp run scoreboard players operation #max cp_tmp = #c16 cp_count
function colorparty:arena/snapshot
scoreboard players set #ready cp_tmp 1
execute if score #debug cp_tmp matches 1 run scoreboard players set state cp_state 0
execute if score #debug cp_tmp matches 1 run function colorparty:ui/cleanup
execute if score #debug cp_tmp matches 1 run return 0
function colorparty:game/to_countdown
