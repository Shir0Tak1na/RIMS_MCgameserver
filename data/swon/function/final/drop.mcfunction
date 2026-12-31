# 一发终局威胁：圈心 (119.5, 119.5) 正上方落下，命中 3×3
# 投放高度固定为 150（竞技场地面约 y=106-107）：TNT 在地面附近起爆，喷溅药水会继续下落；
# 不再使用无重力/动力过弱的高空骷髅、龙息火球，避免终局抽到无效弹种。
scoreboard players set #drop_roll swon_tmp 0
execute store result score #drop_roll swon_tmp run random value 1..10
execute if score #drop_roll swon_tmp matches 1..8 in swon:arena run summon minecraft:tnt 119.5 150 119.5 {fuse:60,Motion:[0.0d,-0.4d,0.0d],Tags:["swon_final"]}
execute if score #drop_roll swon_tmp matches 9..10 in swon:arena run summon minecraft:splash_potion 119.5 150 119.5 {Item:{id:"minecraft:splash_potion",count:1,components:{"minecraft:potion_contents":{potion:"minecraft:harming"}}},Motion:[0.0d,-0.4d,0.0d],Tags:["swon_final"]}
execute store result storage swon:final t int 1 run scoreboard players get #threat_interval swon_tmp
function swon:final/schedule_drop with storage swon:final
