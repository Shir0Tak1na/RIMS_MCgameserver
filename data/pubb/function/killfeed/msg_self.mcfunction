scoreboard players operation #remain rims_kf = alive rims_game
scoreboard players remove #remain rims_kf 1
execute if score #remain rims_kf matches ..-1 run scoreboard players set #remain rims_kf 0
tellraw @a [{"text":"┌──── 淘汰信息 ────","color":"gold","bold":true}]
$tellraw @a [{"text":"│ ","color":"gray"},{"selector":"@s","color":"#ff8080"},{"text":" 因 ","color":"gray"},{"text":"$(cause)","color":"yellow"},{"text":" 误伤了自己","color":"gray"}]
tellraw @a [{"text":"│ 剩余：","color":"gray"},{"score":{"name":"#remain","objective":"rims_kf"}},{"text":" 人","color":"gray"}]
tellraw @a [{"text":"└────────────────","color":"gold","bold":true}]
