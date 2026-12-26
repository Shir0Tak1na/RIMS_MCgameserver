# （macro）{item:"<物品id>",price:"<价格配置键>",count:<数量>,label:"<显示名>"} ：统一购买校验与扣款。
execute unless score #state pit_state matches 1 run tellraw @s {"text":"[天坑商店] 请先加入一场天坑对局。","color":"red"}
execute unless score #state pit_state matches 1 run return 0
execute unless entity @s[tag=pit_player] run tellraw @s {"text":"[天坑商店] 只有参战玩家可以购买。","color":"red"}
execute unless entity @s[tag=pit_player] run return 0
$execute if score @s pit_gold < $(price) pit_cfg run tellraw @s [{"text":"[天坑商店] ","color":"gold","bold":true},{"text":"余额不足：$(label) 需要 ","color":"red"},{"score":{"name":"$(price)","objective":"pit_cfg"}},{"text":" 金币。","color":"red"}]
$execute if score @s pit_gold < $(price) pit_cfg run return 0
$scoreboard players operation @s pit_gold -= $(price) pit_cfg
$give @s $(item) $(count)
$tellraw @s [{"text":"[天坑商店] ","color":"gold","bold":true},{"text":"已购买 $(label)，剩余 ","color":"green"},{"score":{"name":"@s","objective":"pit_gold"}},{"text":" 金币。","color":"green"}]
