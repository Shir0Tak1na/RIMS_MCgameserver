execute if score #ds_rows swon_tmp matches ..3 if data storage swon:runtime death_star_scan run data modify storage swon:runtime death_star_scan.x set value 0
execute if score #ds_rows swon_tmp matches ..3 if data storage swon:runtime death_star_scan run function swon:disaster/effects/main/death_star/scan_row with storage swon:runtime death_star_scan
execute if score #ds_rows swon_tmp matches ..3 if data storage swon:runtime death_star_scan run scoreboard players add #ds_rows swon_tmp 1
execute if score #ds_rows swon_tmp matches ..3 if data storage swon:runtime death_star_scan run scoreboard players add #ds_z swon_tmp 1
execute if score #ds_rows swon_tmp matches 1.. if data storage swon:runtime death_star_scan store result storage swon:runtime death_star_scan.z int 1 run scoreboard players get #ds_z swon_tmp
execute if score #ds_rows swon_tmp matches ..3 if score #ds_z swon_tmp matches ..239 run function swon:disaster/effects/main/death_star/scan_rows
execute if score #ds_rows swon_tmp matches 4 if score #ds_z swon_tmp matches ..239 unless score #ds_sched swon_tmp matches 1 run schedule function swon:disaster/effects/main/death_star/scan_step 1t
execute if score #ds_rows swon_tmp matches 4 if score #ds_z swon_tmp matches ..239 unless score #ds_sched swon_tmp matches 1 run scoreboard players set #ds_sched swon_tmp 1
