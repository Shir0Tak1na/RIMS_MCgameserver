# Per-target radial impulse: normalize the impact->target vector and launch native gusts at that target.
# Charges detonate on the target itself; no catcher or zombie anchor is summoned.
scoreboard players set #rx_negone rx_vec -1
scoreboard players set #rx_thousand rx_vec 1000
execute store result score #rx_dx rx_vec run data get entity @s Pos[0] 1000
execute store result score #rx_dz rx_vec run data get entity @s Pos[2] 1000
scoreboard players operation #rx_dx rx_vec -= #rx_src_x rx_vec
scoreboard players operation #rx_dz rx_vec -= #rx_src_z rx_vec
scoreboard players operation #rx_dx rx_vec *= #rx_mult rx_vec
scoreboard players operation #rx_dz rx_vec *= #rx_mult rx_vec
execute if score #rx_dx rx_vec matches 0 if score #rx_dz rx_vec matches 0 run scoreboard players set #rx_dx rx_vec 650
execute if score #rx_dx rx_vec > #rx_cap_x rx_vec run scoreboard players operation #rx_dx rx_vec = #rx_cap_x rx_vec
execute if score #rx_dx rx_vec < #rx_negcap rx_vec run scoreboard players operation #rx_dx rx_vec = #rx_negcap rx_vec
execute if score #rx_dz rx_vec > #rx_cap_x rx_vec run scoreboard players operation #rx_dz rx_vec = #rx_cap_x rx_vec
execute if score #rx_dz rx_vec < #rx_negcap rx_vec run scoreboard players operation #rx_dz rx_vec = #rx_negcap rx_vec
scoreboard players operation #rx_ax rx_vec = #rx_dx rx_vec
execute if score #rx_ax rx_vec matches ..-1 run scoreboard players operation #rx_ax rx_vec *= #rx_negone rx_vec
scoreboard players operation #rx_az rx_vec = #rx_dz rx_vec
execute if score #rx_az rx_vec matches ..-1 run scoreboard players operation #rx_az rx_vec *= #rx_negone rx_vec
scoreboard players operation #rx_an rx_vec = #rx_ax rx_vec
scoreboard players operation #rx_an rx_vec += #rx_az rx_vec
scoreboard players operation #rx_ux rx_vec = #rx_dx rx_vec
scoreboard players operation #rx_ux rx_vec *= #rx_thousand rx_vec
scoreboard players operation #rx_ux rx_vec /= #rx_an rx_vec
scoreboard players operation #rx_uz rx_vec = #rx_dz rx_vec
scoreboard players operation #rx_uz rx_vec *= #rx_thousand rx_vec
scoreboard players operation #rx_uz rx_vec /= #rx_an rx_vec
scoreboard players operation #rx_nux rx_vec = #rx_ux rx_vec
scoreboard players operation #rx_nux rx_vec *= #rx_negone rx_vec
scoreboard players operation #rx_nuz rx_vec = #rx_uz rx_vec
scoreboard players operation #rx_nuz rx_vec *= #rx_negone rx_vec
data modify storage pubb:ext knock_w set value {}
execute store result storage pubb:ext knock_w.ax double 0.0009 run scoreboard players get #rx_nux rx_vec
execute store result storage pubb:ext knock_w.az double 0.0009 run scoreboard players get #rx_nuz rx_vec
execute store result storage pubb:ext knock_w.bx double 0.0016 run scoreboard players get #rx_nux rx_vec
execute store result storage pubb:ext knock_w.bz double 0.0016 run scoreboard players get #rx_nuz rx_vec
execute store result storage pubb:ext knock_w.mx double 0.0012 run scoreboard players get #rx_ux rx_vec
execute store result storage pubb:ext knock_w.mz double 0.0012 run scoreboard players get #rx_uz rx_vec
function pubb:projectile/impact/knockback_gust with storage pubb:ext knock_w
function pubb:projectile/impact/knockback_gust with storage pubb:ext knock_w
function pubb:projectile/impact/knockback_gust with storage pubb:ext knock_w
function pubb:projectile/impact/knockback_gust with storage pubb:ext knock_w
function pubb:projectile/impact/knockback_gust with storage pubb:ext knock_w
function pubb:projectile/impact/knockback_gust with storage pubb:ext knock_w
function pubb:projectile/impact/knockback_gust with storage pubb:ext knock_w
function pubb:projectile/impact/knockback_gust with storage pubb:ext knock_w
