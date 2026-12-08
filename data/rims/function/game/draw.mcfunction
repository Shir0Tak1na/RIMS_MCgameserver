# 一个活人都没有了：平局
# 已经在结算状态里就不要重复播报 / 重复排 settle
execute if score state rims_game matches 6 run return 0
scoreboard players set state rims_game 6
function rims:game/stop_zone
title @a subtitle {"text":"全员阵亡","color":"gray"}
title @a title {"text":"DRAW","color":"gray","bold":true}
schedule function rims:game/settle 200t
