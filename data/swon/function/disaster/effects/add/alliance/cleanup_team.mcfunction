$team remove swon_t$(id)
scoreboard players add #alliance_cleanup_id swon_tmp 1
execute store result storage swon:runtime alliance.id int 1 run scoreboard players get #alliance_cleanup_id swon_tmp
execute if score #alliance_cleanup_id swon_tmp <= #next swon_id run function swon:disaster/effects/add/alliance/cleanup_team with storage swon:runtime alliance
