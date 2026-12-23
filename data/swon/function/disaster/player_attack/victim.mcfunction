scoreboard players operation #swon_victim swon_id = @s trace_id
# 荆棘与换心链接会嵌套触发受击回调；单独保存本次直接攻击的原始受害者
scoreboard players operation #swon_hit_victim swon_id = @s trace_id
function trace:flush
# 这一击按「玩家」记原因；立刻还原成当前灾害，后面同样的环境伤害不会被带上「玩家」
execute if data storage swon:trace env run data modify storage swon:trace cause set from storage swon:trace env
execute unless data storage swon:trace env run data modify storage swon:trace cause set value "环境"
scoreboard players operation #hit_damage swon_tmp = @s trace_last
scoreboard players operation #hit_damage swon_tmp /= #c100 trace_vals
scoreboard players operation #hit_damage_cent swon_tmp = @s trace_last
execute if score #hit_damage_cent swon_tmp matches 1.. as @a if score @s trace_id = #att trace_vals if entity @s[tag=swon_hunter] run function swon:disaster/player_attack/hunter_heal
execute if data storage swon:runtime active[{id:"clause/cannibalism"}] if score #hit_damage_cent swon_tmp matches 1.. as @a if score @s trace_id = #att trace_vals run function swon:disaster/player_attack/hunter_heal
execute if data storage swon:runtime active[{id:"clause/thorns"}] if score #hit_damage_cent swon_tmp matches 1.. run function swon:disaster/player_attack/retaliate
# 嵌套受击回调结束后，山芋和联盟仍读取最初的直接攻击目标
scoreboard players operation #swon_victim swon_id = #swon_hit_victim swon_id
execute if data storage swon:runtime active[{id:"add/hot_potato"}] run function swon:disaster/player_attack/pass_potato
execute if data storage swon:runtime active[{id:"add/alliance"}] as @a if score @s trace_id = #att trace_vals if items entity @s weapon.mainhand minecraft:paper[minecraft:custom_data~{swon_alliance:1b}] run function swon:disaster/player_attack/alliance
