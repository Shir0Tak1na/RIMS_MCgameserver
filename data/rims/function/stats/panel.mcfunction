tellraw @s {"text":"════════ 属性面板 ════════","color":"aqua","bold":true}
execute store result score #stat_tmp rims_stats_vals run data get entity @s Health 100
function rims:stats/format
data modify storage rims:stats args set value {label:"当前生命"}
function rims:stats/line with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:max_health",label:"生命上限"}
function rims:stats/read with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:attack_damage",label:"攻击力"}
function rims:stats/read with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:attack_speed",label:"攻击速度"}
function rims:stats/read with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:armor",label:"护甲"}
function rims:stats/read with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:armor_toughness",label:"韧性"}
function rims:stats/read with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:movement_speed",label:"移动速度"}
function rims:stats/read with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:knockback_resistance",label:"击退抗性"}
function rims:stats/read with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:entity_interaction_range",label:"实体交互"}
function rims:stats/read with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:block_interaction_range",label:"方块交互"}
function rims:stats/read with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:attack_knockback",label:"攻击击退"}
function rims:stats/read with storage rims:stats args
data modify storage rims:stats args set value {attr:"minecraft:mining_efficiency",label:"挖掘效率"}
function rims:stats/read with storage rims:stats args
tellraw @s {"text":"再次 /trigger rims_stats set 1 查看","color":"dark_gray","italic":true}
