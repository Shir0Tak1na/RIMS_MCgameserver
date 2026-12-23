# 每个被吸入的实体独立计时；到期后沿中心反方向抛出
execute facing entity @e[tag=swon_hurricane,limit=1,sort=nearest] feet run tp @s ^ ^ ^-6
execute if entity @s[type=minecraft:player] run effect give @s minecraft:levitation 1 1 true
execute if entity @s[type=!minecraft:player] run data modify entity @s Motion set value [0.0d,0.9d,0.0d]
tag @s remove swon_hurricane_held
scoreboard players reset @s swon_hurricane
