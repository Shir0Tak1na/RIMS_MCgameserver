tellraw @s {"text":"════════ 伤害加成 ════════","color":"gold","bold":true}
scoreboard players set #1000 rims_stats_vals 1000
scoreboard players set #100 rims_stats_vals 100
scoreboard players set #200 rims_stats_vals 200
scoreboard players set #300 rims_stats_vals 300
scoreboard players set #400 rims_stats_vals 400
scoreboard players set #27 rims_stats_vals 27
scoreboard players set #3000 rims_stats_vals 3000

execute store result score #atk_total rims_stats_vals run attribute @s minecraft:attack_damage get 1000

# 锭剑加成（近似，未把 20 点封顶纳入面板）
scoreboard players set #ingot_c rims_stats_vals 0
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"copper"}] store result score #ingot_n rims_stats_vals run clear @s minecraft:copper_ingot 0
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"copper"}] run scoreboard players operation #ingot_c rims_stats_vals = #ingot_n rims_stats_vals
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"copper"}] run scoreboard players operation #ingot_c rims_stats_vals *= #100 rims_stats_vals
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"iron"}] store result score #ingot_n rims_stats_vals run clear @s minecraft:iron_ingot 0
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"iron"}] run scoreboard players operation #ingot_c rims_stats_vals = #ingot_n rims_stats_vals
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"iron"}] run scoreboard players operation #ingot_c rims_stats_vals *= #200 rims_stats_vals
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"gold"}] store result score #ingot_n rims_stats_vals run clear @s minecraft:gold_ingot 0
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"gold"}] run scoreboard players operation #ingot_c rims_stats_vals = #ingot_n rims_stats_vals
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"gold"}] run scoreboard players operation #ingot_c rims_stats_vals *= #300 rims_stats_vals
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"diamond"}] store result score #ingot_n rims_stats_vals run clear @s minecraft:diamond 0
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"diamond"}] run scoreboard players operation #ingot_c rims_stats_vals = #ingot_n rims_stats_vals
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"diamond"}] run scoreboard players operation #ingot_c rims_stats_vals *= #400 rims_stats_vals

# 异色燧石加成
scoreboard players set #flint_n rims_stats_vals 0
execute store result score #flint_n rims_stats_vals run clear @s minecraft:flint[minecraft:custom_data~{rims_tint:"flint"}] 0
execute if score #flint_n rims_stats_vals matches 30.. run scoreboard players set #flint_n rims_stats_vals 29
scoreboard players operation #flint_c rims_stats_vals = #flint_n rims_stats_vals
scoreboard players operation #flint_c rims_stats_vals *= #27 rims_stats_vals

# 力量效果加成
scoreboard players set #str_c rims_stats_vals 0
execute if data entity @s active_effects[{id:"minecraft:strength"}] store result score #str_amp rims_stats_vals run data get entity @s active_effects[{id:"minecraft:strength"}].amplifier
execute if data entity @s active_effects[{id:"minecraft:strength"}] run scoreboard players add #str_amp rims_stats_vals 1
execute if data entity @s active_effects[{id:"minecraft:strength"}] run scoreboard players operation #str_c rims_stats_vals = #str_amp rims_stats_vals
execute if data entity @s active_effects[{id:"minecraft:strength"}] run scoreboard players operation #str_c rims_stats_vals *= #3000 rims_stats_vals

# 剩余部分 = 总攻击 - 基础 - 锭剑 - 燧石 - 力量
scoreboard players operation #other_c rims_stats_vals = #atk_total rims_stats_vals
scoreboard players operation #other_c rims_stats_vals -= #1000 rims_stats_vals
scoreboard players operation #other_c rims_stats_vals -= #ingot_c rims_stats_vals
scoreboard players operation #other_c rims_stats_vals -= #flint_c rims_stats_vals
scoreboard players operation #other_c rims_stats_vals -= #str_c rims_stats_vals
execute if score #other_c rims_stats_vals matches ..-1 run scoreboard players set #other_c rims_stats_vals 0

scoreboard players operation #stat_tmp rims_stats_vals = #atk_total rims_stats_vals
data modify storage rims:stats args set value {label:"攻击力合计"}
function rims:stats/format3
function rims:stats/line with storage rims:stats args
scoreboard players set #stat_tmp rims_stats_vals 1000
data modify storage rims:stats args.label set value "基础"
function rims:stats/format3
function rims:stats/line with storage rims:stats args
scoreboard players operation #stat_tmp rims_stats_vals = #ingot_c rims_stats_vals
data modify storage rims:stats args.label set value "锭剑"
function rims:stats/format3
function rims:stats/line with storage rims:stats args
scoreboard players operation #stat_tmp rims_stats_vals = #flint_c rims_stats_vals
data modify storage rims:stats args.label set value "异色燧石"
function rims:stats/format3
function rims:stats/line with storage rims:stats args
scoreboard players operation #stat_tmp rims_stats_vals = #str_c rims_stats_vals
data modify storage rims:stats args.label set value "力量"
function rims:stats/format3
function rims:stats/line with storage rims:stats args
scoreboard players operation #stat_tmp rims_stats_vals = #other_c rims_stats_vals
data modify storage rims:stats args.label set value "武器/其他"
function rims:stats/format3
function rims:stats/line with storage rims:stats args
tellraw @s {"text":"1 属性 / 2 伤害加成","color":"dark_gray","italic":true}
