# clause/life_water 收尾逻辑：只清理由本条款施加的短效再生
execute as @a[tag=swon_life_water_healing] run effect clear @s minecraft:regeneration
tag @a remove swon_life_water_healing
scoreboard players reset @a swon_life_water
