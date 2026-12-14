# 抬高 1 格，并给一点上抛速度（0.6，原 0.4 的 1.5 倍），形成抛物线
execute in pubb:arena run tp @s ~ ~1 ~
execute store result score #tnt_y rims_ammo run data get entity @s Motion[1] 1000
scoreboard players add #tnt_y rims_ammo 600
execute store result entity @s Motion[1] double 0.001 run scoreboard players get #tnt_y rims_ammo
