attribute @s minecraft:scale modifier remove rims:mushroom_scale
scoreboard players set @s mushroom_expire 0
attribute @s minecraft:scale modifier add rims:mushroom_scale -0.5 add_multiplied_base
scoreboard players operation @s mushroom_expire = #time rims_buff
scoreboard players add @s mushroom_expire 600
title @s actionbar {"text":"缩小菇：缩小 50%（30 秒）","color":"#ff6b6b","bold":true}
