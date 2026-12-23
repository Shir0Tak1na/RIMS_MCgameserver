function rims:music/stop
execute if score #state swon_state matches 0 run tellraw @s {"text":"[天弃之子] 当前没有进行中的对局。","color":"gray"}
execute if score #state swon_state matches 0 run return 0
# 报名中（6）只是取消报名，不用走清场 / 结算
execute if score #state swon_state matches 6 run function swon:lobby/cancel
execute if score #state swon_state matches 6 run return 0
function swon:disaster/cleanup_all
function swon:game/finish
