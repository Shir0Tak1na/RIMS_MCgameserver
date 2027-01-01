advancement revoke @s only swon:player/killed_player
execute unless dimension swon:arena run return 0
execute unless data storage swon:runtime active[{id:"add/necro_contract"}] run return 0
execute unless entity @s[tag=swon_necro_pending] run return 0
tag @s remove swon_necro_pending
tag @s remove swon_eliminated
tag @s add swon_alive
scoreboard players remove #pending swon_tmp 1
tag @s add trace_on
scoreboard players set @s swon_deaths 0
function trace:reset_one
title @s title {"text":"契约生效","color":"light_purple","bold":true}
tellraw @a [{"selector":"@s","color":"light_purple"},{"text":" 击杀替代成功，重新成为幸存者。","color":"gold"}]
