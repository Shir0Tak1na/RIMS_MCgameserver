# 报名/候场核心（调用方先写好 limits，并已检查本玩法自己的运行状态；主报名位由 join_player 调用、辅助位由 join_aux 调用）
execute unless entity @s[type=minecraft:player] run return 0
function rims:signup/heartbeat
# 只接受已接入统一报名的玩法（1..5、7=Duel）；天坑独立直入，不使用这里的报名名单。
# 不限维度：正在天坑对局中的玩家也可以报名/候场；被征召入场时由目标玩法先调用正常的天坑离场再传送。
execute unless score #game rims_signup matches 1..5 unless score #game rims_signup matches 7 run return 0
# 有开场计划正在进行时：只能报当前玩法的名；直开模式（mode 2）不开放报名
execute if score plan_phase rims_plan matches 1..5 unless score #game rims_signup = plan_game rims_plan run tellraw @s {"text":"[RIMS] 另一场对局正在备场或报名，请稍后再试。","color":"red"}
execute if score plan_phase rims_plan matches 1..5 unless score #game rims_signup = plan_game rims_plan run return 0
execute if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan = #game rims_signup if score plan_mode rims_plan matches 2 run tellraw @s {"text":"[RIMS] 本局为直接开启，不开放报名；请等待下一次报名。","color":"red"}
execute if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan = #game rims_signup if score plan_mode rims_plan matches 2 run return 0
# 跨玩法互斥：已报名另一玩法时先提示并拒绝，不静默覆盖原报名（各玩法仍由各自的退出入口释放）。
execute if entity @s[tag=rims_signup_pending] unless score @s rims_signup_game = #game rims_signup run tellraw @s {"text":"[RIMS] 你已报名其他玩法的候场，请先退出原报名后再报名本玩法。","color":"yellow"}
execute if entity @s[tag=rims_signup_pending] unless score @s rims_signup_game = #game rims_signup run return 0
# 同一玩法同一报名类型：已在名单；不同报名类型（Duel 正常单挑/观战位）：提示先退出再切换
execute if entity @s[tag=rims_signup_pending] if score @s rims_signup_game = #game rims_signup if score @s rims_signup_role = #role rims_signup run tellraw @s {"text":"[RIMS] 你已经在报名名单里了。","color":"gray"}
execute if entity @s[tag=rims_signup_pending] if score @s rims_signup_game = #game rims_signup if score @s rims_signup_role = #role rims_signup run return 0
execute if entity @s[tag=rims_signup_pending] if score @s rims_signup_game = #game rims_signup unless score @s rims_signup_role = #role rims_signup run tellraw @s {"text":"[RIMS] 你已报名该玩法的另一种类型；如需切换请先退出报名再重新选择。","color":"yellow"}
execute if entity @s[tag=rims_signup_pending] if score @s rims_signup_game = #game rims_signup unless score @s rims_signup_role = #role rims_signup run return 0
function rims:signup/count
# 主报名位受 #min/#max 约束；辅助报名位（观战位）只计入 #aux_pending，不占主报名位名额、不设上限
execute if score #role rims_signup matches 1 if score #pending rims_signup >= #max rims_signup run tellraw @s {"text":"[RIMS] 报名人数已满。","color":"red"}
execute if score #role rims_signup matches 1 if score #pending rims_signup >= #max rims_signup run return 0
scoreboard players operation @s rims_signup_game = #game rims_signup
scoreboard players operation @s rims_signup_role = #role rims_signup
tag @s add rims_signup_pending
execute if score #role rims_signup matches 1 run scoreboard players add #pending rims_signup 1
execute if score #role rims_signup matches 2 run scoreboard players add #aux_pending rims_signup 1
scoreboard players operation @s rims_signup_seen = #clock rims_signup
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan = #game rims_signup if score #role rims_signup matches 1 run tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 已报名，当前共 ","color":"green"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"gold"},{"text":" 人。","color":"green"}]
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan = #game rims_signup if score #role rims_signup matches 2 run tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 已报名观战位，当前观战位 ","color":"light_purple"},{"score":{"name":"#aux_pending","objective":"rims_signup"},"color":"gold"},{"text":" 人。","color":"light_purple"}]
execute if score #role rims_signup matches 1 run tellraw @s [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"已加入报名候场，当前共 ","color":"green"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"gold"},{"text":" 人。点击 ","color":"gray"},{"text":"[退出报名]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/function rims:signup/leave"},"hover_event":{"action":"show_text","value":"点击退出报名/候场"}},{"text":" 可退出。","color":"gray"}]
execute if score #role rims_signup matches 2 run tellraw @s [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"已加入观战位候场，当前观战位 ","color":"light_purple"},{"score":{"name":"#aux_pending","objective":"rims_signup"},"color":"gold"},{"text":" 人。点击 ","color":"gray"},{"text":"[退出报名]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/function rims:signup/leave"},"hover_event":{"action":"show_text","value":"点击退出报名/候场"}},{"text":" 可退出。","color":"gray"}]
