tellraw @s {"text":"════════ 属性面板 ════════","color":"aqua","bold":true}
execute store result score #stat_tmp rims_stats_vals run data get entity @s Health 100
function pubb:stats/format
data modify storage pubb:stats args set value {label:"当前生命"}
function pubb:stats/line with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:max_health",label:"生命上限"}
function pubb:stats/read with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:attack_damage",label:"攻击力"}
function pubb:stats/read with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:attack_speed",label:"攻击速度"}
function pubb:stats/read with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:armor",label:"护甲"}
function pubb:stats/read with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:armor_toughness",label:"韧性"}
function pubb:stats/read with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:movement_speed",label:"移动速度"}
function pubb:stats/read with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:knockback_resistance",label:"击退抗性"}
function pubb:stats/read with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:entity_interaction_range",label:"实体交互"}
function pubb:stats/read with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:block_interaction_range",label:"方块交互"}
function pubb:stats/read with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:attack_knockback",label:"攻击击退"}
function pubb:stats/read with storage pubb:stats args
data modify storage pubb:stats args set value {attr:"minecraft:mining_efficiency",label:"挖掘效率"}
function pubb:stats/read with storage pubb:stats args
tellraw @s {"text":"再次 /trigger rims_stats set 1 查看","color":"dark_gray","italic":true}
