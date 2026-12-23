# Player Motion is not writable via /data in 26.3. Retain the vector as short-lived scores.
scoreboard players operation @s rx_kx = #rx_dx rx_vec
scoreboard players operation @s rx_ky = #rx_cap_y rx_vec
scoreboard players operation @s rx_kz = #rx_dz rx_vec
scoreboard players set @s rx_ktime 8
tag @s add rims_knock_active
