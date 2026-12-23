# Player Motion is read-only via command NBT in 26.3. Move in 16 collision-checked substeps; then apply drag and gravity to the next tick velocity.
execute unless entity @s[tag=rims_knock_active] run return 0
scoreboard players operation @s rx_sx = @s rx_kx
scoreboard players operation @s rx_sy = @s rx_ky
scoreboard players operation @s rx_sz = @s rx_kz
scoreboard players operation @s rx_sx /= #rx_knock_sub rx_vec
scoreboard players operation @s rx_sy /= #rx_knock_sub rx_vec
scoreboard players operation @s rx_sz /= #rx_knock_sub rx_vec
scoreboard players operation @s rx_sh = @s rx_sy
scoreboard players add @s rx_sh 1000
execute store result storage pubb:ext knock.dx double 0.001 run scoreboard players get @s rx_sx
execute store result storage pubb:ext knock.dy double 0.001 run scoreboard players get @s rx_sy
execute store result storage pubb:ext knock.dz double 0.001 run scoreboard players get @s rx_sz
execute store result storage pubb:ext knock.hdy double 0.001 run scoreboard players get @s rx_sh
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
function pubb:projectile/player_knock_apply with storage pubb:ext knock
scoreboard players operation @s rx_kx *= #rx_knock_num rx_vec
scoreboard players operation @s rx_kx /= #rx_knock_den rx_vec
scoreboard players operation @s rx_kz *= #rx_knock_num rx_vec
scoreboard players operation @s rx_kz /= #rx_knock_den rx_vec
scoreboard players remove @s rx_ky 60
scoreboard players remove @s rx_ktime 1
execute if score @s rx_ktime matches ..0 run tag @s remove rims_knock_active
