# trace_last is measured in hundredths of a health point; preserve fractional damage.
execute store result score #hunter_hp swon_tmp run data get entity @s Health 100
execute store result score #hunter_max swon_tmp run attribute @s minecraft:max_health get 100
scoreboard players operation #hunter_hp swon_tmp += #hit_damage_cent swon_tmp
execute if score #hunter_hp swon_tmp > #hunter_max swon_tmp run scoreboard players operation #hunter_hp swon_tmp = #hunter_max swon_tmp
execute store result entity @s Health float 0.01 run scoreboard players get #hunter_hp swon_tmp
