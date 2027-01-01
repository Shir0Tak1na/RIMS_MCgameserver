# 单人局没有可替代的幸存者，死亡应直接结算挑战时间
# 淘汰即离队：联盟「每队最多 2 人」只算还在场上的成员；死灵契约早退前也先离队，返场需重新邀请（和平协议 tick 会重新拉回）
team leave @s
execute unless score #solo swon_tmp matches 1 if data storage swon:runtime active[{id:"add/necro_contract"}] run function swon:player/revive_candidate
execute unless score #solo swon_tmp matches 1 if data storage swon:runtime active[{id:"add/necro_contract"}] run scoreboard players add #pending swon_tmp 1
execute unless score #solo swon_tmp matches 1 if data storage swon:runtime active[{id:"add/necro_contract"}] run return 0
# 先清零：受害者没有 swon_att（灾害死亡）时 operation 会静默失败，留着上一次的击杀者
scoreboard players set #killer trace_vals 0
scoreboard players operation #killer trace_vals = @s swon_att
function trace:kill
tellraw @a [{"selector":"@s","color":"gray"},{"text":" 存活 ","color":"gray"},{"score":{"name":"@s","objective":"swon_life"},"color":"aqua"},{"text":" 秒。","color":"gray"}]
tag @s remove swon_alive
tag @s remove swon_hot_carrier
tag @s add swon_eliminated
scoreboard players add #elim swon_tmp 1
tag @s remove trace_on
gamemode spectator @s
tellraw @a [{"selector":"@s","color":"gray"},{"text":" 已被天灾淘汰。","color":"dark_red"}]
