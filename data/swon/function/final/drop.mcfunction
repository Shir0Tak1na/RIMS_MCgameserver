# 一发终局威胁：圈心 (119.5, 119.5) 正上方落下，命中 3×3
scoreboard players set #drop_roll swon_tmp 0
execute store result score #drop_roll swon_tmp run random value 1..10
execute if score #drop_roll swon_tmp matches 1..3 in swon:arena run summon minecraft:tnt 119.5 320 119.5 {fuse:60,Motion:[0.0d,-0.4d,0.0d],Tags:["swon_final"]}
execute if score #drop_roll swon_tmp matches 4..6 in swon:arena run summon minecraft:wither_skull 119.5 320 119.5 {dangerous:1b,power:[0.0d,-0.4d,0.0d],Tags:["swon_final"]}
execute if score #drop_roll swon_tmp matches 7..8 in swon:arena run summon minecraft:dragon_fireball 119.5 320 119.5 {power:[0.0d,-0.4d,0.0d],Motion:[0.0d,-0.4d,0.0d],Tags:["swon_final"]}
execute if score #drop_roll swon_tmp matches 9..10 in swon:arena run summon minecraft:splash_potion 119.5 320 119.5 {Item:{id:"minecraft:splash_potion",count:1,components:{"minecraft:potion_contents":{potion:"minecraft:harming"}}},Motion:[0.0d,-0.4d,0.0d],Tags:["swon_final"]}
execute store result storage swon:final t int 1 run scoreboard players get #threat_interval swon_tmp
function swon:final/schedule_drop with storage swon:final
