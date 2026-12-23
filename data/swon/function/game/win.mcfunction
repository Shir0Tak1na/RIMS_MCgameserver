execute if score #state swon_state matches 0 run return 0
scoreboard players set #state swon_state 5
execute as @a[tag=swon_alive] at @s if dimension swon:arena run title @a title {"text":"冠军","color":"gold","bold":true}
execute as @a[tag=swon_alive] at @s if dimension swon:arena run tellraw @a [{"selector":"@s","color":"gold"},{"text":" 成为天弃之子冠军！","color":"yellow"}]
execute as @a[tag=swon_alive] at @s if dimension swon:arena run tellraw @a [{"selector":"@s","color":"gold"},{"text":" 存活 ","color":"gray"},{"score":{"name":"@s","objective":"swon_life"},"color":"aqua"},{"text":" 秒。","color":"gray"}]
function swon:disaster/cleanup_all
function swon:game/finish
