scoreboard players set #alliance_size swon_tmp 0
$execute as @a[tag=swon_alive,team=swon_t$(id)] run scoreboard players add #alliance_size swon_tmp 1
$execute if score #alliance_size swon_tmp matches ..1 run team add swon_t$(id)
$execute if score #alliance_size swon_tmp matches ..1 run team modify swon_t$(id) friendlyFire false
$execute if score #alliance_size swon_tmp matches ..1 run team join swon_t$(id) @s
$execute if score #alliance_size swon_tmp matches ..1 as @a[tag=swon_alive] if score @s trace_id = #swon_victim swon_id run team join swon_t$(id) @s
execute if score #alliance_size swon_tmp matches ..1 run item replace entity @s weapon.mainhand with minecraft:air