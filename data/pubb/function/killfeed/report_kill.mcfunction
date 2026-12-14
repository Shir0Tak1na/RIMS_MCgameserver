execute in pubb:arena run execute as @a[tag=kf_killer] run function pubb:killfeed/weapon
execute in pubb:arena run execute as @a[tag=kf_killer] run scoreboard players operation #tot rims_kf = @s kf_dmg
scoreboard players operation #dmg rims_kf = @s kf_last
scoreboard players set #ten rims_kf 10
scoreboard players operation #w rims_kf = #dmg rims_kf
scoreboard players operation #w rims_kf /= #ten rims_kf
scoreboard players operation #f rims_kf = #dmg rims_kf
scoreboard players operation #f rims_kf %= #ten rims_kf
execute store result storage pubb:kf dmgw int 1 run scoreboard players get #w rims_kf
execute store result storage pubb:kf dmgf int 1 run scoreboard players get #f rims_kf
scoreboard players operation #w2 rims_kf = #tot rims_kf
scoreboard players operation #w2 rims_kf /= #ten rims_kf
scoreboard players operation #f2 rims_kf = #tot rims_kf
scoreboard players operation #f2 rims_kf %= #ten rims_kf
execute store result storage pubb:kf totw int 1 run scoreboard players get #w2 rims_kf
execute store result storage pubb:kf totf int 1 run scoreboard players get #f2 rims_kf
function pubb:killfeed/msg_kill with storage pubb:kf
scoreboard players reset @s kf_attacker
scoreboard players set @s kf_dmg 0
