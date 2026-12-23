execute store result score #plan_count swon_tmp run data get storage swon:runtime plan.entries
scoreboard players set #plan_index swon_tmp 0
function swon:disaster/activate/loop
execute if data storage swon:runtime plan.entries[0] run tellraw @a {"text":"灾害已锁定并开始生效。","color":"red"}
execute unless data storage swon:runtime plan.entries[0] run tellraw @a {"text":"[天弃之子] 本阶段没有抽到灾害（检查 /function swon:cfg 与注册表）","color":"gray"}
