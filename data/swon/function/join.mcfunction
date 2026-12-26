# /function swon:join：报名/候场入口。统一走 rims:signup（pending + game=4），不再提前拉人/清包/改模式；
# 真正入场在倒计时结束或房主立即发车时由 swon:lobby/finish 消费通用报名名单并传送。
execute unless entity @s[type=minecraft:player] run tellraw @s {"text":"[天弃之子] 只有玩家可以报名。","color":"red"}
execute unless entity @s[type=minecraft:player] run return 0
execute if score #state swon_state matches 1..5 run tellraw @s {"text":"[天弃之子] 对局进行中，等这一局结束再报名。","color":"red"}
execute if score #state swon_state matches 1..5 run return 0
function swon:signup/limits
function rims:signup/join_player
