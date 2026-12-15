# 异色燧石：每层 +1%（add_multiplied_total，乘在攻击力总额上），最多 29 层 → 最多 +29%
# 注意：乘算会把「基础 + 武器 + 锭剑」一起放大，这正是「伤害 +1%」该有的意思
execute if score #c rims_game matches 30.. run scoreboard players set #c rims_game 29
data modify storage pubb:tint args set value {attr:"minecraft:attack_damage", id:"rims:tint_flint"}
execute store result storage pubb:tint args.value double 0.01 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function pubb:tint/apply_mult with storage pubb:tint args
