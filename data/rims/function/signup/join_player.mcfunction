# 报名/候场核心（调用方先写好 limits，并已检查本玩法自己的运行状态）
execute unless entity @s[type=minecraft:player] run return 0
execute unless dimension minecraft:overworld run tellraw @s {"text":"[RIMS] 请在主世界报名/候场。","color":"red"}
execute unless dimension minecraft:overworld run return 0
# 有开场计划正在进行时：只能报当前玩法的名；直开模式（mode 2）不开放报名
execute if score plan_phase rims_plan matches 1..5 unless score #game rims_signup = plan_game rims_plan run tellraw @s {"text":"[RIMS] 另一场对局正在备场或报名，请稍后再试。","color":"red"}
execute if score plan_phase rims_plan matches 1..5 unless score #game rims_signup = plan_game rims_plan run return 0
execute if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan = #game rims_signup if score plan_mode rims_plan matches 2 run tellraw @s {"text":"[RIMS] 本局为直接开启，不开放报名；请等待下一次报名。","color":"red"}
execute if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan = #game rims_signup if score plan_mode rims_plan matches 2 run return 0
execute if entity @s[tag=rims_signup_pending] if score @s rims_signup_game = #game rims_signup run tellraw @s {"text":"[RIMS] 你已经在报名名单里了。","color":"gray"}
execute if entity @s[tag=rims_signup_pending] if score @s rims_signup_game = #game rims_signup run return 0
function rims:signup/count
execute if score #pending rims_signup >= #max rims_signup run tellraw @s {"text":"[RIMS] 报名人数已满。","color":"red"}
execute if score #pending rims_signup >= #max rims_signup run return 0
scoreboard players operation @s rims_signup_game = #game rims_signup
tag @s add rims_signup_pending
scoreboard players add #pending rims_signup 1
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan = #game rims_signup run tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 已报名，当前共 ","color":"green"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"gold"},{"text":" 人。","color":"green"}]
tellraw @s [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"已加入报名候场，当前共 ","color":"green"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"gold"},{"text":" 人。点击 ","color":"gray"},{"text":"[退出报名]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/function rims:signup/leave"},"hover_event":{"action":"show_text","value":"点击退出报名/候场"}},{"text":" 可退出。","color":"gray"}]
