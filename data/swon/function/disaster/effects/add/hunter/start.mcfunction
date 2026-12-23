tag @a[tag=swon_alive] remove swon_hunter
tag @a[tag=swon_alive,sort=random,limit=1] add swon_hunter
give @a[tag=swon_hunter] minecraft:netherite_sword[minecraft:custom_name={text:"执剑者之刃",color:"dark_red",italic:0b},minecraft:custom_data={swon_hunter:1b},minecraft:enchantments={"minecraft:sharpness":5,"minecraft:fire_aspect":2}]
tellraw @a [{"text":"[猎杀者] ","color":"dark_red","bold":true},{"selector":"@a[tag=swon_hunter,limit=1]","color":"red"},{"text":"成为执剑者，目标是击杀其他所有人。","color":"red"}]
