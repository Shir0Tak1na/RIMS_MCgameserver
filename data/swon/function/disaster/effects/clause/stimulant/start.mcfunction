tag @a[tag=swon_alive] remove swon_stimulant_upgrade
execute as @a[tag=swon_alive,nbt={active_effects:[{id:"minecraft:speed",amplifier:1}]}] run tag @s add swon_stimulant_upgrade
# 激活时清掉此前阶段留下的受伤标记：否则本局早先受过伤的人一激活就被判「已被伤害」，拿不到迅捷
scoreboard players reset @a[tag=swon_alive] swon_hurt
