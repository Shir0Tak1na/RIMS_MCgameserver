# /function pit:leave：报名阶段退出候场；对局中沿用旧行为单独离场（保留持久战绩）。
function pit:load
execute unless entity @s[type=minecraft:player] run return 0
# 先处理报名/候场退出（只退出匹配本玩法的 pending；不触碰对局身份）
scoreboard players set #left pit_tmp 0
execute if entity @s[tag=rims_signup_pending,scores={rims_signup_game=6}] run scoreboard players set #left pit_tmp 1
execute if score #left pit_tmp matches 1 run function pit:signup/limits
execute if score #left pit_tmp matches 1 run function rims:signup/leave_game
execute if score #left pit_tmp matches 1 run return 0
execute unless entity @s[tag=pit_player] run tellraw @s {"text":"[天坑] 你当前未报名，也未参加天坑对局。","color":"gray"}
execute unless entity @s[tag=pit_player] run return 0
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 退出了对局。","color":"yellow"}]
# 复用统一离场清理：保留持久档案，仅清除本次会话状态并回主世界。
function pit:player/exit
# 主动离场后立即检查是否已无人在场；最后一人退出时当次就复用 pit:stop 收尾，不等下一次 tick。
function pit:session/check_empty
