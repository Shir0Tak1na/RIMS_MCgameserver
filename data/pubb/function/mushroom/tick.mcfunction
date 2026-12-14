execute unless score #time rims_buff matches -2147483648..2147483647 run scoreboard players set #time rims_buff 0
scoreboard players add #time rims_buff 1
execute in pubb:arena run execute as @a[scores={mushroom_expire=1..}] run function pubb:mushroom/check
