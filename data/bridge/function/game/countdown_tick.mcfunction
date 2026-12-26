# 大厅倒计时：计划管理器接管时读 plan_timer（镜像到 #countdown）并显示剩余秒数
# 没有计划在跑（手工调 start_build / 旧存档）时退回原来 3 秒自走逻辑，保持兼容
gamerule keep_inventory true
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 run function bridge:signup/limits
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 run function rims:signup/prune_ineligible
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 run function rims:signup/tick
execute if score plan_phase rims_plan matches 3 run scoreboard players operation #countdown br_tmp = plan_timer rims_plan
execute unless score plan_phase rims_plan matches 1..5 run scoreboard players remove #countdown br_tmp 1
execute if score plan_phase rims_plan matches 3 run scoreboard players operation #lobby_sec br_time = #countdown br_tmp
execute if score plan_phase rims_plan matches 3 run scoreboard players operation #lobby_sec br_time /= #20 br_tmp
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 if score #countdown br_tmp matches 61.. run title @a actionbar [{"text":"[战桥] 报名中 · 剩余 "},{"score":{"name":"#lobby_sec","objective":"br_time"}},{"text":" 秒 · 已报名 "},{"score":{"name":"#pending","objective":"rims_signup"}},{"text":" 人"}]
execute if score plan_phase rims_plan matches 3 unless score plan_mode rims_plan matches 1 if score #countdown br_tmp matches 61.. run title @a actionbar [{"text":"[战桥] 大厅等待 · 剩余 "},{"score":{"name":"#lobby_sec","objective":"br_time"}},{"text":" 秒"}]
execute if score #countdown br_tmp matches 60 run title @a actionbar {"text":"3","color":"gold","bold":true}
execute if score #countdown br_tmp matches 40 run title @a actionbar {"text":"2","color":"gold","bold":true}
execute if score #countdown br_tmp matches 20 run title @a actionbar {"text":"1","color":"gold","bold":true}
execute unless score plan_phase rims_plan matches 1..5 if score #countdown br_tmp matches ..0 run function bridge:game/go
