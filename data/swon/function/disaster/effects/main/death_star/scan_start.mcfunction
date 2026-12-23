data modify storage swon:runtime death_star_scan set value {z:0,x:0}
scoreboard players set #ds_z swon_tmp 0
function swon:disaster/bounds
scoreboard players operation #ds_min swon_tmp = #hazard_min swon_tmp
scoreboard players operation #ds_max swon_tmp = #hazard_max swon_tmp
schedule clear swon:disaster/effects/main/death_star/scan_step
schedule function swon:disaster/effects/main/death_star/scan_step 1t
