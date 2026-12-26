# 大厅倒计时：计划管理器接管时读 plan_timer 镜像到 #countdown；没有计划时按旧 3 秒自走
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 run function colorparty:signup/limits
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 run function rims:signup/prune_ineligible
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 run function rims:signup/tick
execute if score plan_phase rims_plan matches 3 run scoreboard players operation #countdown cp_tmp = plan_timer rims_plan
execute unless score plan_phase rims_plan matches 1..5 run scoreboard players remove #countdown cp_tmp 1
execute if score plan_phase rims_plan matches 3 run scoreboard players operation #lobby_sec cp_tmp = #countdown cp_tmp
execute if score plan_phase rims_plan matches 3 run scoreboard players operation #lobby_sec cp_tmp /= #20 cp_tmp
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 if score #countdown cp_tmp matches 61.. run title @a actionbar [{"text":"[色盲派对] 报名中 · 剩余 "},{"score":{"name":"#lobby_sec","objective":"cp_tmp"}},{"text":" 秒 · 已报名 "},{"score":{"name":"#pending","objective":"rims_signup"}},{"text":" 人"}]
execute if score plan_phase rims_plan matches 3 unless score plan_mode rims_plan matches 1 if score #countdown cp_tmp matches 61.. run title @a actionbar [{"text":"[色盲派对] 大厅等待 · 剩余 "},{"score":{"name":"#lobby_sec","objective":"cp_tmp"}},{"text":" 秒"}]
execute if score #countdown cp_tmp matches 60 run title @a title {"text":"3","color":"aqua","bold":true}
execute if score #countdown cp_tmp matches 40 run title @a title {"text":"2","color":"aqua","bold":true}
execute if score #countdown cp_tmp matches 20 run title @a title {"text":"1","color":"aqua","bold":true}
execute unless score plan_phase rims_plan matches 1..5 if score #countdown cp_tmp matches ..0 run function colorparty:round/first
