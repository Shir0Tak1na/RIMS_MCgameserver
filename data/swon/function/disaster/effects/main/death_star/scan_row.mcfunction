execute store result score #ds_x swon_tmp run data get storage swon:runtime death_star_scan.x
$execute if score #ds_x swon_tmp >= #ds_min swon_tmp if score #ds_x swon_tmp <= #ds_max swon_tmp if score #ds_z swon_tmp >= #ds_min swon_tmp if score #ds_z swon_tmp <= #ds_max swon_tmp in swon:arena positioned $(x) 319 $(z) positioned over motion_blocking run setblock ~ ~-1 ~ minecraft:air
scoreboard players add #ds_x swon_tmp 1
execute if score #ds_x swon_tmp matches ..239 store result storage swon:runtime death_star_scan.x int 1 run scoreboard players get #ds_x swon_tmp
execute if score #ds_x swon_tmp matches ..239 run function swon:disaster/effects/main/death_star/scan_row with storage swon:runtime death_star_scan
