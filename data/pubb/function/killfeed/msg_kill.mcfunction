scoreboard players operation #remain rims_kf = alive rims_game
scoreboard players remove #remain rims_kf 1
execute if score #remain rims_kf matches ..-1 run scoreboard players set #remain rims_kf 0
tellraw @a [{"text":"┌──── 淘汰信息 ────","color":"gold","bold":true}]
execute in pubb:arena run tellraw @a [{"text":"│ ","color":"gray"},{"selector":"@s","color":"#ff8080"},{"text":" 被 ","color":"gray"},{"selector":"@a[tag=kf_killer,limit=1]","color":"#7fd4ff"},{"text":" 淘汰","color":"gray"}]
$tellraw @a [{"text":"│ 武器：","color":"gray"},{"text":"$(weapon)","color":"aqua"}]
$tellraw @a [{"text":"│ 本次伤害：","color":"gray"},{"text":"$(dmgw).$(dmgf)","color":"yellow"}]
$tellraw @a [{"text":"│ 本局总伤害：","color":"gray"},{"text":"$(totw).$(totf)","color":"yellow"}]
tellraw @a [{"text":"│ 剩余：","color":"gray"},{"score":{"name":"#remain","objective":"rims_kf"}},{"text":" 人","color":"gray"}]
tellraw @a [{"text":"└────────────────","color":"gold","bold":true}]
