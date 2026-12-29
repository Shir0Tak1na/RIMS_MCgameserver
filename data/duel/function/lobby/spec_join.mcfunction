# @s 非参赛玩家点击 [点击观战]（未预报名观战位的临时观战）：仅主世界可点击；记录主世界位置、切旁观并传送到当前地图观战点。
execute unless score #state duel_state matches 2..3 run return 0
execute if entity @s[tag=duel_fighter] run return 0
execute if entity @s[tag=duel_spec] run tellraw @s {"text":"[Duel] 你已经在观战中了。","color":"gray"}
execute if entity @s[tag=duel_spec] run return 0
execute unless dimension minecraft:overworld run tellraw @s {"text":"[Duel] 请在主世界点击观战。","color":"red"}
execute unless dimension minecraft:overworld run return 0
function duel:game/prepare_spec
