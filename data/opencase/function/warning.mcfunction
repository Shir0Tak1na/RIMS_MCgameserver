#源代码，用于提示位置opencase：awarenotice函数
execute as @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] at @s run summon firework_rocket ~ 90 ~ {FireworksItem:{id:"minecraft:firework_rocket",components:{"minecraft:fireworks":{flight_duration:2,explosions:[{shape:"large_ball",colors:[16711680],fade_colors:[15619156],has_trail:true,has_twinkle:true}]}}}}
