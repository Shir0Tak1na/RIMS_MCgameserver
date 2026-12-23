# 给 current 补齐 name（中文名）与 lvl（I/II/III），供 activate/current 写伤害追溯的原因
# 手写计划（manual.entries）没有 name，退回用 id 本身
execute unless data storage swon:runtime current.name run data modify storage swon:runtime current.name set from storage swon:runtime current.id
execute unless data storage swon:runtime current.name_en run data modify storage swon:runtime current.name_en set from storage swon:runtime current.id
execute store result score #tier swon_tmp run data get storage swon:runtime current.tier
data modify storage swon:runtime current.lvl set value "I"
execute if score #tier swon_tmp matches 2 run data modify storage swon:runtime current.lvl set value "II"
execute if score #tier swon_tmp matches 3.. run data modify storage swon:runtime current.lvl set value "III"
# 直接伤害灾害只在实际受伤时提示；其余灾害参与生效期间的轮播
data modify storage swon:runtime current.ab_hit set value 0
execute if data storage swon:runtime current{id:"main/acid_rain"} run data modify storage swon:runtime current.ab_hit set value 1
execute if data storage swon:runtime current{id:"main/drought"} run data modify storage swon:runtime current.ab_hit set value 1
execute if data storage swon:runtime current{id:"main/death_star"} run data modify storage swon:runtime current.ab_hit set value 1
execute if data storage swon:runtime current{id:"add/claustro"} run data modify storage swon:runtime current.ab_hit set value 1
execute if data storage swon:runtime current{id:"add/social_fear"} run data modify storage swon:runtime current.ab_hit set value 1
execute if data storage swon:runtime current{id:"add/suspension_bridge"} run data modify storage swon:runtime current.ab_hit set value 1
execute if data storage swon:runtime current{id:"add/no_light"} run data modify storage swon:runtime current.ab_hit set value 1
execute if data storage swon:runtime current{id:"add/dark_fear"} run data modify storage swon:runtime current.ab_hit set value 1
execute if data storage swon:runtime current{id:"add/hyperactive"} run data modify storage swon:runtime current.ab_hit set value 1
execute if data storage swon:runtime current{id:"add/brittle"} run data modify storage swon:runtime current.ab_hit set value 1
