# /function pit:leave：玩家单独退出本场天坑；只清理自己的身份与状态，不中断其他玩家或对局。
function pit:load
execute unless entity @s[type=minecraft:player] run return 0
execute unless entity @s[tag=pit_player] run tellraw @s {"text":"[天坑] 你当前未参加天坑对局。","color":"gray"}
execute unless entity @s[tag=pit_player] run return 0
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 退出了对局。","color":"yellow"}]
# 复用统一离场清理：保留持久档案，仅清除本次会话状态并回主世界。
function pit:player/exit
# 主动离场后立即检查是否已无人在场；最后一人退出时当次就复用 pit:stop 收尾，不等下一次 tick。
function pit:session/check_empty
