# 遍历 1..#next 找 @s 当前所在的 swon_t<N> 队（找到或到顶即停）
execute if score #alliance_team swon_tmp matches 1.. run return 0
execute if score #alliance_scan swon_tmp >= #alliance_scan_max swon_tmp run return 0
scoreboard players add #alliance_scan swon_tmp 1
execute store result storage swon:runtime alliance.id int 1 run scoreboard players get #alliance_scan swon_tmp
function swon:disaster/player_attack/alliance_scan with storage swon:runtime alliance
execute if score #alliance_team swon_tmp matches 0 run function swon:disaster/player_attack/alliance_find
