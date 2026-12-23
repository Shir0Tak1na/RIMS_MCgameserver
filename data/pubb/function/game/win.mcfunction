# 只剩最后一个人：结算冠军
# 注意 title 的 subtitle 必须在 title 之前设置，否则不会显示
# 已经在结算状态里就不要重复播报 / 重复排 settle
execute if score state rims_game matches 6 run return 0
# 本局结束：停掉音乐
function rims:music/stop
scoreboard players set state rims_game 6
function pubb:game/stop_zone
# 兜底：确保结算后没有任何空投链残留
function pubb:drop/stop
execute in pubb:arena run execute as @a[tag=alive] run title @s subtitle {"text":"你是最后的幸存者","color":"yellow"}
execute in pubb:arena run execute as @a[tag=alive] run title @s title {"text":"VICTORY","color":"gold","bold":true}
execute in pubb:arena run execute as @a[tag=!alive] run title @s subtitle {"text":"最后一名幸存者诞生","color":"yellow"}
execute in pubb:arena run execute as @a[tag=!alive] run title @s title {"text":"GAME OVER","color":"gold","bold":true}
execute in pubb:arena run tellraw @a {"text":"[Game] 本局结束！冠军：","color":"gold","bold":true,"extra":[{"selector":"@a[tag=alive]","color":"gold"}]}
schedule function pubb:game/settle 200t
