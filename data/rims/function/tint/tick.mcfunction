# 异色材料：每 tick 清掉自身上次加的修饰器，再按背包里的数量重算
# 注意：皮革（max_health）不在这里移除——每 tick 移除会把当前血量夹到基础值，改由 rims:tint/leather 只在层数变化时重设
attribute @s minecraft:attack_knockback modifier remove rims:tint_stick
attribute @s minecraft:movement_speed modifier remove rims:tint_feather
attribute @s minecraft:burning_time modifier remove rims:tint_paper
attribute @s minecraft:attack_damage modifier remove rims:tint_flint
attribute @s minecraft:armor modifier remove rims:tint_brick
attribute @s minecraft:explosion_knockback_resistance modifier remove rims:tint_gunpowder
attribute @s minecraft:knockback_resistance modifier remove rims:tint_string
attribute @s minecraft:block_break_speed modifier remove rims:tint_coal
attribute @s minecraft:block_break_speed modifier remove rims:tint_charcoal
attribute @s minecraft:water_movement_efficiency modifier remove rims:tint_clay
attribute @s minecraft:attack_speed modifier remove rims:tint_redstone
attribute @s minecraft:block_interaction_range modifier remove rims:tint_book
attribute @s minecraft:entity_interaction_range modifier remove rims:tint_book_entity
attribute @s minecraft:armor_toughness modifier remove rims:tint_quartz
attribute @s minecraft:max_absorption modifier remove rims:tint_amethyst
attribute @s minecraft:fall_damage_multiplier modifier remove rims:tint_slime

# 逐个材料统计（只数带 rims_tint 标记的）；16 种全部都要有，否则对应的修饰器只删不加
execute store result score #c rims_game run clear @s minecraft:feather[minecraft:custom_data~{rims_tint:"feather"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/feather
execute store result score #c rims_game run clear @s minecraft:flint[minecraft:custom_data~{rims_tint:"flint"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/flint
execute store result score #c rims_game run clear @s minecraft:string[minecraft:custom_data~{rims_tint:"string"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/string
execute store result score #c rims_game run clear @s minecraft:leather[minecraft:custom_data~{rims_tint:"leather"}] 0
execute run function rims:tint/leather
execute store result score #c rims_game run clear @s minecraft:stick[minecraft:custom_data~{rims_tint:"stick"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/stick
execute store result score #c rims_game run clear @s minecraft:coal[minecraft:custom_data~{rims_tint:"coal"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/coal
execute store result score #c rims_game run clear @s minecraft:charcoal[minecraft:custom_data~{rims_tint:"charcoal"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/charcoal
execute store result score #c rims_game run clear @s minecraft:paper[minecraft:custom_data~{rims_tint:"paper"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/paper
execute store result score #c rims_game run clear @s minecraft:clay_ball[minecraft:custom_data~{rims_tint:"clay_ball"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/clay_ball
execute store result score #c rims_game run clear @s minecraft:brick[minecraft:custom_data~{rims_tint:"brick"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/brick
execute store result score #c rims_game run clear @s minecraft:redstone[minecraft:custom_data~{rims_tint:"redstone"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/redstone
execute store result score #c rims_game run clear @s minecraft:gunpowder[minecraft:custom_data~{rims_tint:"gunpowder"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/gunpowder
execute store result score #c rims_game run clear @s minecraft:book[minecraft:custom_data~{rims_tint:"book"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/book
execute store result score #c rims_game run clear @s minecraft:quartz[minecraft:custom_data~{rims_tint:"quartz"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/quartz
execute store result score #c rims_game run clear @s minecraft:amethyst_shard[minecraft:custom_data~{rims_tint:"amethyst_shard"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/amethyst_shard
execute store result score #c rims_game run clear @s minecraft:slime_ball[minecraft:custom_data~{rims_tint:"slime_ball"}] 0
execute if score #c rims_game matches 1.. run function rims:tint/slime_ball
