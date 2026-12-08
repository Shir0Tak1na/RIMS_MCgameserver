# 在安全区中心堆一个点位标记（spreadplayers 之后再散开）
scoreboard players remove loot_n safe_zone 1
execute at @e[type=armor_stand,tag=zonez_centre,limit=1] run summon armor_stand ~ ~ ~ {Tags:["loot_point"],Invisible:true,NoGravity:true,Marker:true,Invulnerable:true}
execute if score loot_n safe_zone matches 1.. run schedule function opencase:loot/summon_point 1t
execute if score loot_n safe_zone matches 0 run function opencase:loot/spread
